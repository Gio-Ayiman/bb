package pro.bakoai.apipvittransaction.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum HtmlTemplate {
    MERCHANT_WARNING("merchant-warning.html", "Préavis de désactivation"),
    MERCHANT_DEACTIVATED("merchant-deactivated.html", "Votre compte a été désactivé");

    private final String filename;
    private final String title;
}
