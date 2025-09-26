package pro.bakoai.apipvittransaction.core.utils;

import io.micrometer.common.KeyValues;

import java.time.LocalDateTime;

public interface Const {
    String TRANSACTION_CODE         = "TRX";
    String PAYMENT_CODE             = "PAY";
    String QR_PAYMENT_CODE          = "PAYQR";
    String GIVE_CHANGE_CODE         =  "GCH";
    String REF_CODE                 = "REF";
    String REPATRIATION_CODE        = "REP";
    String SYSTEM                   = "SYSTEM";
    String CALLBACK                 = "CALLBACK";
    String KYC                      = "KYC";

    String XAF_CURRENCY             = "XAF";
    String GA_COUNTRY               = "GA";
    String CFA_CURRENCY             = "CFA";
    String FAILED                   = "FAILED";
    String SUCCESS                  = "SUCCESS";
    String R                        = "R";
    String REPATRIATION = "REPATRIATION TO %s";

    String COMMISSION_REF_CODE =    "COM";
}
