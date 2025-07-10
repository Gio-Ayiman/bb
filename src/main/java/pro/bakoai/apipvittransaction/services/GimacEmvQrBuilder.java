package pro.bakoai.apipvittransaction.services;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

public class GimacEmvQrBuilder {

    private final Map<String, String> data = new LinkedHashMap<>();
    private final Map<String, String> additionalData = new LinkedHashMap<>();

    public GimacEmvQrBuilder withPayloadFormatIndicator() {
        data.put("00", "01");
        return this;
    }

    public GimacEmvQrBuilder withPointOfInitiationMethod(boolean isDynamic) {
        data.put("01", isDynamic ? "12" : "11");
        return this;
    }

    public GimacEmvQrBuilder withMerchantAccountInfo(String gimacId, String walletId, String acquirerId) {
        String content = "00" + String.format("%02d", gimacId.length()) + gimacId +
                "01" + String.format("%02d", walletId.length()) + walletId +
                "02" + String.format("%02d", acquirerId.length()) + acquirerId;
        data.put("55", String.format("%02d", content.length()) + content);
        return this;
    }

    public GimacEmvQrBuilder withMerchantCategoryCode(String categoryCode) {
        data.put("52", String.format("%02d", categoryCode.length()) + categoryCode);
        return this;
    }

    public GimacEmvQrBuilder withTransactionCurrency(String currency) {
        data.put("53", String.format("%02d", currency.length()) + currency);
        return this;
    }

    public GimacEmvQrBuilder withTransactionAmount(String amount) {
        if (amount != null && !amount.isEmpty()) {
            data.put("54", String.format("%02d", amount.length()) + amount);
        }
        return this;
    }

    public GimacEmvQrBuilder withCountryCode(String countryCode) {
        data.put("58", String.format("%02d", countryCode.length()) + countryCode);
        return this;
    }

    public GimacEmvQrBuilder withMerchantName(String merchantName) {
        data.put("59", String.format("%02d", merchantName.length()) + merchantName);
        return this;
    }

    public GimacEmvQrBuilder withMerchantCity(String merchantCity) {
        data.put("60", String.format("%02d", merchantCity.length()) + merchantCity);
        return this;
    }

    public GimacEmvQrBuilder withAdditionalData(String tag, String value) {
        additionalData.put(tag, value);
        return this;
    }

    public GimacEmvQrBuilder withGimacPayData(String rid, String purpose, String callbackUrl) {
        StringBuilder gimacPay = new StringBuilder();
        gimacPay.append("00").append(String.format("%02d", rid.length())).append(rid);
        gimacPay.append("01").append(String.format("%02d", purpose.length())).append(purpose);
        gimacPay.append("02").append(String.format("%02d", callbackUrl.length())).append(callbackUrl);

        String value = "50" + String.format("%02d", gimacPay.length()) + gimacPay;
        data.put("62", String.format("%02d", value.length()) + value);

        return this;
    }


    private String calculateCRC(String data) {
        int crc = 0xFFFF;
        for (char c : data.toCharArray()) {
            crc ^= (c << 8);
            for (int i = 0; i < 8; i++) {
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

        if (!additionalData.isEmpty()) {
            StringBuilder additional = new StringBuilder();
            for (Map.Entry<String, String> entry : additionalData.entrySet()) {
                additional.append(entry.getKey())
                        .append(String.format("%02d", entry.getValue().length()))
                        .append(entry.getValue());
            }
            String additionalDataTag = additional.toString();
            builder.append(additionalDataTag)
                    .append(String.format("%02d", additionalDataTag.length()))
                    .append(additionalDataTag);
        }

        String dataForCrc = builder.toString() + "6304";
        String crc = calculateCRC(dataForCrc);
        builder.append("63")
                .append("04")
                .append(crc);

        return builder.toString();
    }
}
