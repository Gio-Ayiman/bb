package pro.bakoai.apipvittransaction.utils;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pro.bakoai.apipvittransaction.config.AirtelFeeProperties;
import pro.bakoai.apipvittransaction.core.utils.Helper;
import pro.bakoai.apipvittransaction.entities.AbstractTransaction;
import pro.bakoai.apipvittransaction.entities.TransactionAmounts;
import pro.bakoai.apipvittransaction.enums.Operator;
import pro.bakoai.apipvittransaction.enums.TransactionCharge;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AirtelFeesTest {
    private AirtelFeeProperties properties;

    @BeforeEach
    void setup() {
        properties = new AirtelFeeProperties();
        properties.setCommissionFeeRate(0.01);
    }

    private AbstractTransaction mockTransaction(double amount, TransactionCharge ownerCharge, TransactionCharge opCharge) {
        AbstractTransaction tx = new AbstractTransaction() {};
        tx.setAmount(amount);
        tx.setCharge(ownerCharge);
        tx.setOpCharge(opCharge);
        tx.setOperator(Operator.AIRTEL_MONEY);
        return tx;
    }

    @Test
    void testCustomerSupporteTout() {
        var tx = mockTransaction(10_000.0, TransactionCharge.CUSTOMER, TransactionCharge.CUSTOMER);
        TransactionAmounts result = Helper.calculateAirtelAmounts(tx, 250.0, properties);

        assertEquals(10250.0, result.getAmountSentToOperator());
        assertEquals(10000.0, result.getAmountToReversed());
    }

    @Test
    void testMerchantSupporteTout() {
        var tx = mockTransaction(10_000.0, TransactionCharge.MERCHANT, TransactionCharge.MERCHANT);
        TransactionAmounts result = Helper.calculateAirtelAmounts(tx, 250.0,  properties);

        assertEquals(9900.99, result.getAmountSentToOperator());
        assertEquals(9650.99, result.getAmountToReversed());
    }

    @Test
    void testCustomerSupporteCT_MerchantO() {
        var tx = mockTransaction(10_000.0, TransactionCharge.CUSTOMER, TransactionCharge.MERCHANT);
        TransactionAmounts result = Helper.calculateAirtelAmounts(tx, 250.0, properties);

        assertEquals(10148.51, result.getAmountSentToOperator());
        assertEquals(9898.51, result.getAmountToReversed());
    }

    @Test
    void testMerchantSupporteCT_CustomerO() {
        var tx = mockTransaction(10_000.0, TransactionCharge.MERCHANT, TransactionCharge.CUSTOMER);
        TransactionAmounts result = Helper.calculateAirtelAmounts(tx, 250.0, properties);

        assertEquals(10000.0, result.getAmountSentToOperator());
        assertEquals(9750.0, result.getAmountToReversed());
    }
}
