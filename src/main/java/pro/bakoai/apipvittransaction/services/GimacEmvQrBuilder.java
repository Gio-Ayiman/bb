package pro.bakoai.apipvittransaction.services;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

public class GimacEmvQrBuilder {

    private final Map<String, String> data = new LinkedHashMap<>();

    public GimacEmvQrBuilder withPayloadFormatIndicator() {
        data.put("00", "01");
        return this;
    }

    public GimacEmvQrBuilder withPointOfInitiationMethod(boolean isDynamic) {
        data.put("01", isDynamic ? "12" : "11");
        return this;
    }

    public GimacEmvQrBuilder withMerchantAccountInfo(String globalId, String walletId, String acquirerId) {
        StringBuilder content = new StringBuilder();
        content.append("00").append(String.format("%02d", globalId.length())).append(globalId);
        content.append("01").append(String.format("%02d", walletId.length())).append(walletId);
        content.append("02").append(String.format("%02d", acquirerId.length())).append(acquirerId);
        data.put("35", content.toString());
        return this;
    }

    public GimacEmvQrBuilder withMerchantCategoryCode(String categoryCode) {
        data.put("52", categoryCode);
        return this;
    }

    public GimacEmvQrBuilder withTransactionCurrency(String currency) {
        data.put("53", currency);
        return this;
    }

    public GimacEmvQrBuilder withTransactionAmount(String amount) {
        if (amount != null && !amount.isEmpty()) {
            data.put("54", amount);
        }
        return this;
    }

    public GimacEmvQrBuilder withCountryCode(String countryCode) {
        data.put("58", countryCode);
        return this;
    }

    public GimacEmvQrBuilder withMerchantName(String merchantName) {
        data.put("59", merchantName);
        return this;
    }

    public GimacEmvQrBuilder withMerchantCity(String merchantCity) {
        data.put("60", merchantCity);
        return this;
    }

    public GimacEmvQrBuilder withMerchantInformationLanguage(String language, String name, String city) {
        StringBuilder content = new StringBuilder();
        content.append("00").append(String.format("%02d", language.length())).append(language);
        content.append("01").append(String.format("%02d", name.length())).append(name);
        content.append("02").append(String.format("%02d", city.length())).append(city);
        data.put("64", content.toString());
        return this;
    }

    public GimacEmvQrBuilder withGimacPayData(String rid, String purpose, String callbackUrl, String media, String location, String presence, String reference) {
        StringBuilder gimacPay = new StringBuilder();
        gimacPay.append("00").append(String.format("%02d", rid.length())).append(rid);
        gimacPay.append("01").append(String.format("%02d", purpose.length())).append(purpose);
//        gimacPay.append("02").append(String.format("%02d", callbackUrl.length())).append(callbackUrl);

        String subTag05 = null;

        if (reference != null && !reference.isEmpty()) {
            subTag05 = "05" + String.format("%02d", reference.length()) + reference;
        }

        String subTag50 = "50" +
                String.format("%02d", gimacPay.length()) +
                gimacPay;

        String channel = media + location + presence;
        String subTag11 = "11" + String.format("%02d", channel.length()) + channel;

        // Combine les deux sous-tags dans le tag 62
        String combinedAdditionalData = subTag11 + subTag50;

        if (subTag05 != null) combinedAdditionalData = subTag05 + combinedAdditionalData;

        data.put("62", combinedAdditionalData);

        return this;
    }

    private String calculateCRC(String input) {
        int crc = 0xFFFF;
        for (int i = 0; i < input.length(); i++) {
            crc ^= (input.charAt(i) << 8);
            for (int j = 0; j < 8; j++) {
                if ((crc & 0x8000) != 0) {
                    crc = (crc << 1) ^ 0x1021;
                } else {
                    crc <<= 1;
                }
            }
        }
        crc &= 0xFFFF;
        return String.format("%04X", crc);
    }

    public String build() {
        StringBuilder builder = new StringBuilder();

        for (Map.Entry<String, String> entry : data.entrySet()) {
            builder.append(entry.getKey())
                    .append(String.format("%02d", entry.getValue().length()))
                    .append(entry.getValue());
        }

        String dataForCrc = builder.toString() + "6304";
        String crc = calculateCRC(dataForCrc);

        builder.append("63")
                .append("04")
                .append(crc);

        return builder.toString();
    }

    public String toJson() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.enable(SerializationFeature.INDENT_OUTPUT);
        try {
            return mapper.writeValueAsString(this.data);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Erreur lors de la sérialisation JSON de l'attribut data", e);
        }
    }
}
