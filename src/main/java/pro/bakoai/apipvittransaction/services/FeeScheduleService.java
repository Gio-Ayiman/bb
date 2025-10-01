package pro.bakoai.apipvittransaction.services;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import pro.bakoai.apipvittransaction.core.exceptions.UnprocessableOperationException;
import pro.bakoai.apipvittransaction.core.exceptions.enums.ErrorEnum;
import pro.bakoai.apipvittransaction.core.utils.Helper;
import pro.bakoai.apipvittransaction.entities.*;
import pro.bakoai.apipvittransaction.entities.request.RepatriationAccountType;
import pro.bakoai.apipvittransaction.enums.Operator;
import pro.bakoai.apipvittransaction.enums.TransactionOperation;
import pro.bakoai.apipvittransaction.repositories.FeeScheduleRepository;
import pro.bakoai.apipvittransaction.repositories.OperatorFeeScheduleRepository;
import pro.bakoai.apipvittransaction.repositories.PvitFeeScheduleRepository;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class FeeScheduleService {
    private final PvitFeeScheduleRepository pvitFeeScheduleRepository;
    private final OperatorFeeScheduleRepository operatorFeeScheduleRepository;
    private final RepatriationFeeScheduleService repatriationFeeScheduleService;
    private final AccountOperationService accountOperationService;
    private final FeeScheduleRepository feeScheduleRepository;

    @Deprecated
    public Double feesCalculation(AccountOperation accountOperation, TransactionOperation transactionType, Operator operator, Double amount) {
        log.info("feeCalculation({}, {}, {}, {})", accountOperation.getCode(), transactionType, operator, amount);
        List<PVitFeeSchedule> feeSchedules = pvitFeeScheduleRepository.findAllByOperatorCodeAndTypeTransactionCodeAndOperationAccountId(operator.name(), transactionType.name(), accountOperation.getId());

        AtomicReference<Boolean> amountIsInSchedule = new AtomicReference<>(Boolean.FALSE);

        if (!feeSchedules.isEmpty()) {
            feeSchedules.forEach(feeSchedule -> {
                if (Helper.isBetween(amount, feeSchedule.getMin(), feeSchedule.getMax()))
                    amountIsInSchedule.updateAndGet(v -> Boolean.TRUE);
            });

            log.info("amount is in schedule {}", amountIsInSchedule.get());

            if (!amountIsInSchedule.get()) {
                throwErrorIfScheduleIsNotImplemented(feeSchedules, amount);
            }
        }

        if (feeSchedules.isEmpty()) {
            feeSchedules = pvitFeeScheduleRepository.findAllByOperatorCodeAndTypeTransactionCode(operator.name(), transactionType.name());
            throwErrorIfScheduleIsNotImplemented(feeSchedules, amount);
        }


        feeSchedules.forEach(feeSchedule -> {
            if (feeSchedule.getTypeTransactionCode() != null && feeSchedule.getTypeTransactionId() == null)
                throw new UnprocessableOperationException(ErrorEnum.NULL_TRANSACTION_TYPE_IDENTIFIER);
            if (feeSchedule.getOperatorCode() != null && feeSchedule.getOperatorId() == null)
                throw new UnprocessableOperationException(ErrorEnum.NULL_OPERATOR_IDENTIFIER);

            if (!feeSchedule.getActive()) {
                throw new UnprocessableOperationException(ErrorEnum.FEES_SCHEDULE_NOT_ACTIVE);
            }
        });

        return Helper.feesCalculation(feeSchedules.get(0), amount);
    }

    public Double feesCalculationV2(AccountOperation accountOperation, TransactionOperation transactionType, String operator, Double amount) {
        log.info("feeCalculation({}, {}, {}, {})", accountOperation.getCode(), transactionType, operator, amount);

        FeeSchedule feeSchedule = accountOperation.getFeeSchedule() != null ? accountOperation.getFeeSchedule() : feeScheduleRepository.findByIsDefaultTrue().get();


        // 1. Rechercher la grille spécifique
        /*List<PVitFeeSchedule> feeSchedules = pvitFeeScheduleRepository.findAllByOperatorCodeAndTypeTransactionCodeAndOperationAccountId(
                operator, transactionType.name(), accountOperation.getId());*/
        /*List<PVitFeeSchedule> feeSchedules = pvitFeeScheduleRepository.findAllByFeeScheduleAndOperatorCodeAndTypeTransactionCodeAndOperationAccountId(
                feeSchedule, operator, transactionType.name(), accountOperation.getId());*/

        List<PVitFeeSchedule> feeSchedules = pvitFeeScheduleRepository.findAllByFeeScheduleIdAndOperatorCodeAndTypeTransactionCode(
                feeSchedule.getId(), operator, transactionType.name()
        );

        // 2. Si vide, chercher la grille générale (celles sans compte d’opération)
        if (feeSchedules.isEmpty()) {
            throw new UnprocessableOperationException(ErrorEnum.FEES_SCHEDULE_NOT_IMPLEMENTED, amount.toString());
        }
        /*if (feeSchedules.isEmpty()) {
            feeSchedules = pvitFeeScheduleRepository.findAllByFeeScheduleAndOperatorCodeAndTypeTransactionCodeAndOperationAccountIdIsNull(feeSchedule, operator, transactionType.name());

        }*/

        feeSchedules.forEach(pVitFeeSchedule -> {
            if (pVitFeeSchedule.getTypeTransactionCode() != null && pVitFeeSchedule.getTypeTransactionId() == null)
                throw new UnprocessableOperationException(ErrorEnum.NULL_TRANSACTION_TYPE_IDENTIFIER);
            if (pVitFeeSchedule.getOperatorCode() != null && pVitFeeSchedule.getOperatorId() == null)
                throw new UnprocessableOperationException(ErrorEnum.NULL_OPERATOR_IDENTIFIER);
            if (!pVitFeeSchedule.getActive()) {
                throw new UnprocessableOperationException(ErrorEnum.FEES_SCHEDULE_NOT_ACTIVE);
            }
        });

        // 4. Filtrer uniquement l’intervalle correspondant au montant
        Optional<PVitFeeSchedule> matchingSchedule = feeSchedules.stream()
                .filter(schedule -> Helper.isBetween(amount, schedule.getMin(), schedule.getMax()))
                .findFirst();

        if (matchingSchedule.isEmpty()) {
            throwErrorIfScheduleIsNotImplemented(feeSchedules, amount);
        }

        return Helper.feesCalculation(matchingSchedule.get(), amount);
    }


    public Double getMin(String operatorCode) {
        Optional<PVitFeeSchedule> feeSchedule = pvitFeeScheduleRepository.findAllByOperatorCode(operatorCode).stream().min(Comparator.comparingDouble(PVitFeeSchedule::getMin));

        if (feeSchedule.isPresent()) return feeSchedule.get().getMin();

        throw new UnprocessableOperationException(ErrorEnum.FEES_SCHEDULE_NOT_IMPLEMENTED);
    }

    public Double operatorFeesScheduleCalculation(TransactionOperation transactionType, String operator, Double amount) {
        log.info("feesOperatorCalculation({}, {}, {})", transactionType, operator, amount);

        List<OperatorFeeSchedule> feeSchedules = operatorFeeScheduleRepository.findAllByOperatorCodeAndTypeTransactionCode(operator, transactionType.name());


        if (feeSchedules.isEmpty()) {
            return 0.0;
        }

        feeSchedules.forEach(feeSchedule -> {
            if (feeSchedule.getOperatorCode() != null && feeSchedule.getOperatorId() == null)
                throw new UnprocessableOperationException(ErrorEnum.NULL_OPERATOR_IDENTIFIER);

            if (!feeSchedule.getActive()) {
                throw new UnprocessableOperationException(ErrorEnum.FEES_SCHEDULE_NOT_ACTIVE);
            }
        });

        Optional<OperatorFeeSchedule> matchingSchedule = feeSchedules.stream()
                .filter(schedule -> Helper.isBetween(amount, schedule.getMin(), schedule.getMax()))
                .findFirst();

        if (matchingSchedule.isEmpty()) {
            throwErrorIfScheduleIsNotImplemented(feeSchedules, amount);
        }

        return Helper.feesCalculation(matchingSchedule.get(), amount);


    }


    public Double repatriationFessScheduleCalculation(RepatriationAccountType repatriationAccountType, Double amount) {
        List<RepatriationFeeSchedules> feeSchedules = repatriationFeeScheduleService.findAllByRepatriationAccountType(repatriationAccountType);
        AtomicReference<Boolean> amountIsInSchedule = new AtomicReference<>(Boolean.FALSE);

        if (!feeSchedules.isEmpty()) {
            feeSchedules.forEach(feeSchedule -> {
                if (Helper.isBetween(amount, feeSchedule.getMin(), feeSchedule.getMax()))
                    amountIsInSchedule.updateAndGet(v -> Boolean.TRUE);
            });

            log.info("amount is in schedule {}", amountIsInSchedule.get());

            if (!amountIsInSchedule.get()) {
                throwErrorIfRepatriationScheduleIsNotImplemented(feeSchedules, amount);
            }
        }

        feeSchedules.forEach(feeSchedule -> {
            if (!feeSchedule.getActive()) {
                throw new UnprocessableOperationException(ErrorEnum.FEES_SCHEDULE_NOT_ACTIVE);
            }
        });

        return Helper.repatriationFeesCalculation(feeSchedules, amount);
    }

    private void throwErrorIfScheduleIsNotImplemented(List<? extends SuperFeeSchedule> feeSchedules, Double amount) {
        AtomicReference<Boolean> isBetween = new AtomicReference<>(Boolean.FALSE);

        feeSchedules.forEach(feeSchedule -> {
            log.info("Amount {}, Min {}, Max {}", amount, feeSchedule.getMin(), feeSchedule.getMax());
            if (Helper.isBetween(amount, feeSchedule.getMin(), feeSchedule.getMax()))
                isBetween.updateAndGet(v -> Boolean.TRUE);
        });

        if (!isBetween.get())
            throw new UnprocessableOperationException(ErrorEnum.FEES_SCHEDULE_NOT_IMPLEMENTED, amount.toString());
    }

    private void throwErrorIfRepatriationScheduleIsNotImplemented(List<RepatriationFeeSchedules> feeSchedules, Double amount) {
        AtomicReference<Boolean> isBetween = new AtomicReference<>(Boolean.FALSE);

        feeSchedules.forEach(feeSchedule -> {
            log.info("Amount {}, Min {}, Max {}", amount, feeSchedule.getMin(), feeSchedule.getMax());
            if (Helper.isBetween(amount, feeSchedule.getMin(), feeSchedule.getMax()))
                isBetween.updateAndGet(v -> Boolean.TRUE);
        });

        if (!isBetween.get())
            throw new UnprocessableOperationException(ErrorEnum.FEES_SCHEDULE_NOT_IMPLEMENTED, amount.toString());
    }

    public PvitFeesResponse getTotalFees(String accountOperationCode, Double amount, TransactionOperation transactionOperation) {
        log.debug("accountOperationCode={}, amount={}, operation {}", accountOperationCode, amount, transactionOperation);

        AccountOperation accountOperation = accountOperationService.getOneByCode(accountOperationCode);
        Operator operator = Operator.valueOf(accountOperation.getOperator().getCode());

        Double fees = feesCalculationV2(accountOperation, transactionOperation, operator.name(), amount);
        Double operatorFees = operatorFeesScheduleCalculation(transactionOperation, operator.name(), amount);

        return PvitFeesResponse.builder()
                .fees(fees)
                .operatorFees(operatorFees)
                .build();
    }

    public FeesResponseV2 getTotalFees(String accountOperationCode, Double amount, TransactionOperation transactionOperation, String operatorCode) {
        log.debug("accountOperationCode={}, amount={}, operation {}, operatorCode {}", accountOperationCode, amount, transactionOperation, operatorCode);

        AccountOperation accountOperation = accountOperationService.getOneByCode(accountOperationCode);

        Double fees = feesCalculationV2(accountOperation, transactionOperation, operatorCode, amount);
        Double operatorFees = operatorFeesScheduleCalculation(transactionOperation, operatorCode, amount);

        Double totalFees = fees + operatorFees;
        Double totalAmount = totalFees + amount;

        return FeesResponseV2.builder()
                .fees(totalFees)
                .totalAmount(totalAmount)
                .build();
    }
}
