package pro.bakoai.apipvittransaction.mappers;

import org.springframework.stereotype.Component;
import pro.bakoai.apipvittransaction.entities.StatusResponse;
import pro.bakoai.apipvittransaction.entities.dtos.InternalTransactionStatusDto;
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

    public InternalTransactionStatusDto toTransactionStatusDto(TransactionStatus status, String message, String voucherCode, String purchaseReference, String realReferenceId) {
        if (status == null) return null;

        return InternalTransactionStatusDto.builder()
                .purchaseReference(purchaseReference)
                .message(message)
                .status(status)
                .realReferenceId(realReferenceId)
                .voucherCode(voucherCode)
                .apiSource("GIMAC")
                .build();
    }
}
