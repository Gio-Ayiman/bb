package pro.bakoai.apipvittransaction.core.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Compatibilité interop avec le Encrypter Laravel :
 * - CBC : payload = base64(JSON{ iv: b64, value: b64, mac: hex, tag: "" })
 *         mac = HMAC-SHA256(iv_b64 + value_b64, key_binaire)
 * - GCM : payload = base64(JSON{ iv: b64, value: b64, mac: "",  tag: b64(16 bytes) })
 *
 * Clés attendues en Base64 (comme dans Laravel).
 */
@Service
@Slf4j
public class PVitEncrypterService {

    @Value("${application.encryption-key}")
    private String encryptionKeyB64; // Base64

    @Value("${application.previous-encryption-key:}")
    private String previousEncryptionKeyB64; // Base64 (optionnel)

    /**
     * Doit correspondre EXACTEMENT à Laravel :
     *  aes-128-cbc | aes-256-cbc | aes-128-gcm | aes-256-gcm
     */
    @Value("${application.encryption-cipher}")
    private String encryptionCipher;

    private static final SecureRandom RNG = new SecureRandom();

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .setPropertyNamingStrategy(PropertyNamingStrategies.LOWER_CAMEL_CASE);

    // ---------- API publique ----------

    /**
     * Déchiffre un payload Laravel (base64(JSON{iv,value,mac,tag})).
     */
    public String decryptString(String payloadBase64) {
        try {
            return decryptWithKey(payloadBase64, parseKey(encryptionKeyB64));
        } catch (Exception e) {
            if (previousEncryptionKeyB64 != null && !previousEncryptionKeyB64.isEmpty()) {
                try {
                    return decryptWithKey(payloadBase64, parseKey(previousEncryptionKeyB64));
                } catch (Exception ex) {
                    throw new RuntimeException("Échec du déchiffrement avec les deux clés", ex);
                }
            }
            throw new RuntimeException("Échec du déchiffrement", e);
        }
    }

    /**
     * Chiffre une chaîne et retourne un payload Laravel base64(JSON{iv,value,mac,tag}).
     * Utile si tu veux produire depuis Java un payload consommable par Laravel.
     */
    public String encryptString(String plain) {
        try {
            return encryptWithKey(plain, parseKey(encryptionKeyB64));
        } catch (Exception e) {
            throw new RuntimeException("Échec du chiffrement", e);
        }
    }

    // ---------- Implé compatibilité Laravel ----------

    private String decryptWithKey(String payloadBase64, byte[] key) throws Exception {
        LaravelPayload p = parsePayload(payloadBase64);
        String cipher = encryptionCipherNormalized();

        byte[] iv = b64(p.iv);
        byte[] ct = b64(p.value);

        switch (cipher) {
            case "aes-128-cbc":
            case "aes-256-cbc": {
                ensureKeyLen(key, 16, 32);
                // MAC = HMAC-SHA256(iv_b64 + value_b64, key_bin)
                byte[] macExpected = hmacSha256(key, p.iv + p.value);
                byte[] macProvided = hexToBytes(p.mac);
                if (!constantTimeEquals(macExpected, macProvided)) {
                    throw new IllegalStateException("MAC invalide");
                }
                Cipher c = Cipher.getInstance("AES/CBC/PKCS5Padding");
                c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new IvParameterSpec(iv));
                byte[] pt = c.doFinal(ct);
                return new String(pt, StandardCharsets.UTF_8);
            }
            case "aes-128-gcm":
            case "aes-256-gcm": {
                ensureKeyLen(key, 16, 32);
                byte[] tag = (p.tag == null || p.tag.isEmpty()) ? null : b64(p.tag);
                if (tag == null || tag.length != 16) {
                    throw new IllegalStateException("Tag GCM manquant ou invalide");
                }
                // Java attend ciphertext||tag dans doFinal
                byte[] ctPlusTag = new byte[ct.length + tag.length];
                System.arraycopy(ct, 0, ctPlusTag, 0, ct.length);
                System.arraycopy(tag, 0, ctPlusTag, ct.length, tag.length);

                Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
                GCMParameterSpec spec = new GCMParameterSpec(128, iv); // 128-bit tag
                c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), spec);
                byte[] pt = c.doFinal(ctPlusTag);
                return new String(pt, StandardCharsets.UTF_8);
            }
            default:
                throw new IllegalArgumentException("Cipher non supporté: " + encryptionCipher);
        }
    }

    private String encryptWithKey(String plain, byte[] key) throws Exception {
        String cipher = encryptionCipherNormalized();
        LaravelPayload p = new LaravelPayload();

        switch (cipher) {
            case "aes-128-cbc":
            case "aes-256-cbc": {
                ensureKeyLen(key, 16, 32);
                byte[] iv = new byte[16]; // CBC IV = 16
                RNG.nextBytes(iv);

                Cipher c = Cipher.getInstance("AES/CBC/PKCS5Padding");
                c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new IvParameterSpec(iv));
                byte[] ct = c.doFinal(plain.getBytes(StandardCharsets.UTF_8));

                p.iv = b64encode(iv);
                p.value = b64encode(ct);
                p.tag = ""; // pas de tag en CBC
                // MAC hex sur iv_b64 + value_b64
                byte[] mac = hmacSha256(key, p.iv + p.value);
                p.mac = bytesToHex(mac);
                break;
            }
            case "aes-128-gcm":
            case "aes-256-gcm": {
                ensureKeyLen(key, 16, 32);
                byte[] iv = new byte[12]; // GCM IV = 12
                RNG.nextBytes(iv);

                // En Java, on récupère ciphertext||tag via doFinal, ou bien on demande tag via getParameters (plus lourd).
                Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
                GCMParameterSpec spec = new GCMParameterSpec(128, iv);
                c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), spec);
                byte[] out = c.doFinal(plain.getBytes(StandardCharsets.UTF_8));
                // Séparer ct et tag (tag 16 bytes)
                if (out.length < 16) throw new IllegalStateException("Sortie GCM trop courte");
                int ctLen = out.length - 16;
                byte[] ct = Arrays.copyOfRange(out, 0, ctLen);
                byte[] tag = Arrays.copyOfRange(out, ctLen, out.length);

                p.iv = b64encode(iv);
                p.value = b64encode(ct);
                p.tag = b64encode(tag);
                p.mac = ""; // mac vide en GCM
                break;
            }
            default:
                throw new IllegalArgumentException("Cipher non supporté: " + encryptionCipher);
        }

        // JSON → base64 (comme Laravel)
        String json = MAPPER.writeValueAsString(Map.of(
                "iv", p.iv,
                "value", p.value,
                "mac", p.mac,
                "tag", p.tag
        ));
        return b64encode(json.getBytes(StandardCharsets.UTF_8));
    }

    // ---------- Helpers ----------

    private String encryptionCipherNormalized() {
        return Objects.requireNonNull(encryptionCipher, "Cipher manquant")
                .toLowerCase(Locale.ROOT).trim();
    }

    private byte[] parseKey(String keyB64) {
        if (keyB64 == null || keyB64.isEmpty()) {
            throw new IllegalStateException("Clé de chiffrement PVit manquante");
        }
        byte[] key = b64(keyB64);
        int len = key.length;
        if (!(len == 16 || len == 32)) {
            // Laravel supporte 16 (128) ou 32 (256)
            throw new IllegalArgumentException("Longueur de clé AES invalide: " + len + " octets (attendu 16 ou 32)");
        }
        return key;
    }

    private static LaravelPayload parsePayload(String payloadBase64) throws Exception {
        if (payloadBase64 == null || payloadBase64.isEmpty()) {
            throw new IllegalArgumentException("Payload vide");
        }
        String json = new String(b64(payloadBase64), StandardCharsets.UTF_8);
        LaravelPayload p = MAPPER.readValue(json, LaravelPayload.class);

        if (p.iv == null || p.value == null || p.mac == null) {
            throw new IllegalArgumentException("Payload JSON incomplet");
        }
        return p;
    }

    private static byte[] b64(String s) {
        // tolère URL-safe et padding manquant
        String fixed = s.replace('-', '+').replace('_', '/');
        int pad = (4 - (fixed.length() % 4)) % 4;
        fixed += "=".repeat(pad);
        return Base64.getDecoder().decode(fixed);
    }

    private static String b64encode(byte[] bytes) {
        return Base64.getEncoder().encodeToString(bytes);
    }

    private static byte[] hmacSha256(byte[] key, String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key, "HmacSHA256"));
        return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
    }

    private static boolean constantTimeEquals(byte[] a, byte[] b) {
        if (a == null || b == null) return false;
        if (a.length != b.length) return false;
        int r = 0;
        for (int i = 0; i < a.length; i++) r |= (a[i] ^ b[i]);
        return r == 0;
    }

    private static byte[] hexToBytes(String s) {
        if (s == null) return new byte[0];
        int len = s.length();
        if (len == 0) return new byte[0];
        if ((len & 1) != 0) throw new IllegalArgumentException("Hex invalide (longueur impaire)");
        byte[] out = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            out[i / 2] = (byte) Integer.parseInt(s.substring(i, i + 2), 16);
        }
        return out;
    }

    private static String bytesToHex(byte[] data) {
        StringBuilder sb = new StringBuilder(data.length * 2);
        for (byte b : data) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    private static void ensureKeyLen(byte[] key, int... allowed) {
        int len = key.length;
        for (int a : allowed) if (len == a) return;
        throw new IllegalArgumentException("Longueur de clé non supportée: " + len + " octets");
    }

    // ---------- DTO interne ----------

    private static final class LaravelPayload {
        public String iv;     // base64
        public String value;  // base64 (ciphertext)
        public String mac;    // hex (CBC) ou "" (GCM)
        public String tag;    // base64 (GCM) ou "" (CBC)
    }
}
