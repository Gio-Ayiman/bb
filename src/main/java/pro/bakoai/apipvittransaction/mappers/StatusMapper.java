package pro.bakoai.apipvittransaction.mappers;

import org.springframework.stereotype.Component;
import pro.bakoai.apipvittransaction.core.utils.Helper;
import pro.bakoai.apipvittransaction.entities.AbstractTransaction;
import pro.bakoai.apipvittransaction.entities.StatusResponse;
import pro.bakoai.apipvittransaction.entities.dtos.InternalTransactionStatusDto;
import pro.bakoai.apipvittransaction.entities.request.AirtelStatusWithCredentialsRequest;
import pro.bakoai.apipvittransaction.entities.request.OrabankStatusResponse;
import pro.bakoai.apipvittransaction.entities.request.v2.GimacStatusResponse;
import pro.bakoai.apipvittransaction.enums.TransactionStatus;
import pro.bakoai.apipvittransaction.http.entities.AirtelStatusResponse;

@Component
public class StatusMapper {


    public InternalTransactionStatusDto toTransactionStatusDto(AirtelStatusResponse airtelStatusResponse) {
        if (airtelStatusResponse == null) return null;

        return InternalTransactionStatusDto.builder()
                .transactionId(airtelStatusResponse.getReferenceId())
                .message(airtelStatusResponse.getMessage())
                .status(airtelStatusResponse.getStatus())
                .realReferenceId(airtelStatusResponse.getReferenceId())
                .build();
    }


    public InternalTransactionStatusDto toTransactionStatusDto(StatusResponse statusResponse) {
        if (statusResponse == null) return null;

        return InternalTransactionStatusDto.builder()
                .transactionId(statusResponse.getOperatorReference())
                .message(null)
                .status(TransactionStatus.valueOf(statusResponse.getStatus()))
                .realReferenceId(statusResponse.getRealReferenceId())
                .build();
    }

    public InternalTransactionStatusDto toTransactionStatusDto(OrabankStatusResponse statusResponse) {
        if (statusResponse == null) return null;

        return InternalTransactionStatusDto.builder()
                .transactionId(statusResponse.getOperatorReference())
                .message(null)
                .status(TransactionStatus.valueOf(statusResponse.getStatus()))
                .realReferenceId(statusResponse.getOperatorReference())
                .build();
    }

    public AirtelStatusWithCredentialsRequest toAirtelStatusWithCredentials(AbstractTransaction transaction, String clientId, String clientSecret) {
        return AirtelStatusWithCredentialsRequest.builder()
                .transactionId(transaction.getOperatorTransactionId())
                .country(Helper.formatCountryForAirtelRequest(transaction.getCountry()))
                .currency(Helper.formatCurrencyForAirtelRequest(transaction.getCurrency()))
                .operation(transaction.getOperation())
                .clientId(clientId)
                .clientSecret(clientSecret)
                .type("B2C")
                .build();
    }

    public InternalTransactionStatusDto toTransactionStatusDto(String operatorReference, TransactionStatus status, String message, String voucherCode, String realReferenceId) {
        if (status == null) return null;

        return InternalTransactionStatusDto.builder()
                .transactionId(operatorReference)
                .message(message)
                .status(status)
                .realReferenceId(realReferenceId)
                .voucherCode(voucherCode)
                .apiSource("GIMAC")
                .build();
    }
}
