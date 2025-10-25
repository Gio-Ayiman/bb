package pro.bakoai.apipvittransaction.services;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pro.bakoai.apipvittransaction.entities.AbstractTransaction;
import pro.bakoai.apipvittransaction.entities.dtos.InternalTransactionStatusDto;
import pro.bakoai.apipvittransaction.event.UpdateTransactionStatusEvent;

@Service
@RequiredArgsConstructor
@Slf4j
public class StatusTxService {
    private final TransactionDispatcherService dispatcher;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public void proceedStatusAndPublish(AbstractTransaction tx, InternalTransactionStatusDto status) {
        dispatcher.updateTransactionStatus(tx, status);
        eventPublisher.publishEvent(new UpdateTransactionStatusEvent(this, status, tx.getOperatorTransactionId()));
    }
}
