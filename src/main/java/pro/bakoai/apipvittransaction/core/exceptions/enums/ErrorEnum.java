package pro.bakoai.apipvittransaction.core.exceptions.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public enum ErrorEnum {
    // SYSTEM EXCEPTION
    INTERNAL_SERVER_ERROR(500, 500,"SOMETHING_WENT_WRONG", "Something went wrong, please contact support."),
    NULL_ENTITY(400, 1111111, "NULL_ENTITY", "The entity passed is null"),
    ENTITY_NOT_FOUND(404, 1111112, "NOT_FOUND", "The entity passed is not found. %s"),
    UNPROCESSABLE_OPERATION(500, 1111113, "UNPROCESSABLE_OPERATION", null),
    HTTP_EXCEPTION(500,1111114, "HTTP_CLIENT_ERROR", "An error occurred while processing the request"),
    NO_SUCH_FILE(404, 1111115, "NO_SUCH_FILE", "No such file"),
    PROVIDER_EXCEPTION(500, 1111116, "PROVIDER_ERROR", "An error occurred please contact support"),
    JSON_CONVERSION_EXCEPTION(500, 1111117, "JSON_CONVERSION_ERROR", "Cannot convert %s into json"),

    // CONSTRAINT
    CONSTRAINT_VIOLATION(422, 8000, "CONSTRAINT_VIOLATION", null),

    // OPERATION ACCOUNT
    OPERATION_ACCOUNT_NOT_ACTIVE(403, 3001, "OPERATION_ACCOUNT_NOT_ACTIVE", "This operation account is not active"),
    OPERATION_ACCOUNT_INSUFFICIENT_BALANCE(402, 2000, "OPERATION_ACCOUNT_INSUFFICIENT_BALANCE", "Insufficient balance for this transaction"),
    SYSTEM_ACCOUNT_INSUFFICIENT_BALANCE(402, 2020, "SYSTEM_ACCOUNT_INSUFFICIENT_BALANCE", "Insufficient balance for this transaction"),
    OPERATION_ACCOUNT_BALANCE_REACHED(402, 2001, "OPERATION_ACCOUNT_BALANCE_REACHED", "The operating account balance has been reached"),

    CUSTOMER_BLOCKED(403, 3014, "CUSTOMER_BLOCKED", "This customer is blocked"),
    CUSTOMER_PIN_NOT_SET(403, 3022, "CUSTOMER_PIN_NOT_SET", "The pin of the customer is not set"),
    CUSTOMER_UNKNOWN(403, 3023, "UNKNOWN_CUSTOMER", "This customer is unknown"),

    // FESS SCHEDULE
    FEES_SCHEDULE_NOT_IMPLEMENTED(501, 9000, "FEES_SCHEDULE_NOT_IMPLEMENTED", "Fees schedule is not implemented for this amount %s"),
    FEES_SCHEDULE_NOT_ACTIVE(502, 9002, "FEES_SCHEDULE_NOT_ACTIVE", "Fees schedule is not active"),


    // TRANSACTION
    TRANSACTION_REFERENCE_ALREADY_EXISTS(409,5000, "TRANSACTION_REFERENCE_ALREADY_EXISTS", "The reference identifier %s already exists"),
    TRANSACTION_AMOUNT_TOO_LOW(403, 3018, "TRANSACTION_AMOUNT_TOO_LOW", "The transaction amount is below the minimum allowed threshold"),
    AMBIGUOUS_TRANSACTION(409,5001, "AMBIGUOUS_TRANSACTION", "The transaction is ambiguous"),
    TRANSACTION_NOT_FOUND(404,4007, "TRANSACTION_NOT_FOUND", "This transaction %s is not found"),
    TRANSACTION_EXPIRED(410,6000, "TRANSACTION_EXPIRED", "This transaction has expired"),
    TRANSACTION_LINK_USED(409, 5002, "TRANSACTION_LINK_USED", "This transaction link has been used"),
    NULL_TRANSACTION_TYPE_IDENTIFIER(501, 5003, "NULL_TRANSACTION_TYPE_IDENTIFIER", "Transaction type identifier is null"),


    //OPERATOR
    NULL_OPERATOR_IDENTIFIER(400, 1007, "NULL_OPERATOR_IDENTIFIER", "Operator identifier is null"),
    OPERATOR_FEATURE_NOT_IMPLEMENTED(501, 9001, "OPERATOR_FEATURE_NOT_IMPLEMENTED", "This transaction type %s is not implemented for operator %s"),
    OPERATOR_NOT_FOUND(404, 4005, "OPERATOR_NOT_FOUND", "This operator is not found"),

    // URLF
    URL_NOT_ACTIVE(500, 3011, "URL_NOT_ACTIVE", "This url is not active"),

    // REPATRIATION
    REPATRIATION_ACCOUNT_NOT_FOUND(404, 4008, "REPATRIATION_ACCOUNT_NOT_FOUND", "This repatriation account is not found"),
    REPATRIATION_ACCOUNT_NOT_ACTIVE(    403, 4009, "REPATRIATION_ACCOUNT_NOT_ACTIVE", "This repatriation account is not active"),
    TYPE_TRANSACTION_NOT_VALID(422, 8000 , "CONSTRAINT_VIOLATION" ,"Invalid Type Transaction. Must match PAYMENT|GIVE_CHANGE"),
    ACCOUNT_INFORMATION_UNAVAILABLE(400, 4011, "ACCOUNT_INFORMATION_UNAVAILABLE", "Sorry, information about this account is not available."),
    FEATURE_NOT_AVAILABLE(400, 9000, "FEATURE_NOT_AVAILABLE" , "Feature not available in test environment" );


    private final int httpStatusCode;
    private final int code;
    private final String type;
    private final String message;
}
