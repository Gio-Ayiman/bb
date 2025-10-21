package pro.bakoai.apipvittransaction.resources;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pro.bakoai.apipvittransaction.services.CronService;

@RestController
@RequestMapping("/cron")
@RequiredArgsConstructor
public class CronResource {
    private final CronService cronService;


    @GetMapping("reset-sequences")
    public String resetSequence() {
        cronService.resetSequences();

        return "Sequences reset successfully";
    }


    @GetMapping("update-account-balance")
    public String updateAccountBalance(@RequestParam int limit) {
        cronService.updateAllAccountBalancesWithRepatriations(limit);

        return "Account balance update successfully";
    }

    @GetMapping("update-account-test-balance")
    public String updateAccountTestBalance(@RequestParam int limit) {
        cronService.updateAccountTestBalances(limit);

        return "Account Test balance update successfully";
    }

    @GetMapping("check-failed-transactions")
    public String checkFailedTransaction(@RequestParam int limit, @RequestParam(defaultValue = "15") int hoursAgo) {
        cronService.checkFailedTransaction(limit, hoursAgo);

        return "Failed transactions checked successfully";
    }

    @GetMapping("process-repatriation")
    public String processRepatriation(@RequestParam int limit) {
        cronService.processWaitingRepatriation(limit);

        return "repatriation processing successfully";
    }

    @GetMapping("update-operator-transaction-id")
    public String updateOperationTransactionId(@RequestParam int limit) {
        cronService.updateRealOperatorTransactionId(limit);

        return "Update success";
    }

    @GetMapping("process-commission")
    public String proceedCommission() {
        cronService.proceedRepatriationCommission();
        return "Commission proceed successfully";
    }

    @GetMapping("lock-merchant")
    public String lockMerchant(@RequestParam int days) {
        cronService.lockMerchant(days);
        return "Merchants lock processing ... ";
    }

    @GetMapping("archive-transactions")
    public String archiveTransactions(@RequestParam int limitMonth, @RequestParam int limitTrans) {
        cronService.archiveOldTransactions(limitMonth, limitTrans);
        return "Archive transactions processing ... ";
    }

    @GetMapping("archive-to-history")
    public String archiveToHistory(@RequestParam int limitDays, @RequestParam int limitTrans) {
        cronService.archiveOldTransactionsToHistory(limitDays, limitTrans);
        return "Archive transactions processing ... ";
    }

    public String alertInactiveMerchants(@RequestParam int monthToLock, @RequestParam int daysToPrevent) {
        cronService.alertInactiveMerchants(monthToLock, daysToPrevent);
        return "Merchants alert inactive processing ... ";
    }

    @GetMapping("merchants/warning-alerts")
    public String sendWarning(@RequestParam int inactivityDays, @RequestParam int daysBeforeDeactivation) {
        cronService.alertInactiveMerchants(inactivityDays, daysBeforeDeactivation);
        return "Merchants alert inactive processing ... ";
    }

    @GetMapping("merchants/final-warning-alerts")
    public String sendFinalWarnings(@RequestParam int inactivityDays,
                                                  @RequestParam int fromDaysBeforeDeactivation,
                                                  @RequestParam int toDaysBeforeDeactivation) {
        cronService.sendFinalInactiveMerchants(inactivityDays, fromDaysBeforeDeactivation, toDaysBeforeDeactivation);
        return "Merchants final alert inactive processing ... ";
    }

    @GetMapping("psig/download")
    public String getPsigFile() {
        cronService.downloadPsigFile();
        return "Psig Download processing ... ";
    }

    @GetMapping("psig/reconcile")
    public String reconcilePsigFile() {
        cronService.reconcilePsigFile();
        return "Psig Reconcile processing ... ";
    }

}
