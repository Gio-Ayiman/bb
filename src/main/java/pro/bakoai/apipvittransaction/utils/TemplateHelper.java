package pro.bakoai.apipvittransaction.utils;

import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class TemplateHelper {
    public static String loadHtmlTemplate(String filename) {
        try {
            var resource = new ClassPathResource("templates/" + filename);
            return Files.readString(resource.getFile().toPath(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Erreur lors du chargement du template HTML : " + filename, e);
        }
    }
}
