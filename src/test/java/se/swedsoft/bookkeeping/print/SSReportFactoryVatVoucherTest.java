package se.swedsoft.bookkeeping.print;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import se.swedsoft.bookkeeping.data.SSAccount;
import se.swedsoft.bookkeeping.data.SSVoucher;
import se.swedsoft.bookkeeping.data.SSVoucherRow;
import se.swedsoft.bookkeeping.gui.util.SSBundle;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class SSReportFactoryVatVoucherTest {

    private static final String NOT_BALANCED = "vatcontrol2015.voucherdialog.notbalanced";
    private static final String ZERO = "vatcontrol2015.voucherdialog.zero";

    @Test
    void acceptsBalancedVoucher() {
        SSVoucher voucher = voucher(
                debet(2610, "1000.40"),
                credit(2650, "1000"),
                credit(3740, "0.40"));

        assertThat(SSReportFactory.findVatVoucherError(voucher)).isEmpty();
    }

    @Test
    void acceptsVoucherWhereOutgoingAndIncomingVatCancelOut() {
        SSVoucher voucher = voucher(
                debet(2610, "1000"),
                credit(2640, "1000"));

        assertThat(SSReportFactory.findVatVoucherError(voucher)).isEmpty();
    }

    @Test
    void rejectsVoucherWithoutRows() {
        assertThat(SSReportFactory.findVatVoucherError(voucher())).contains(ZERO);
    }

    @Test
    void rejectsVoucherWithZeroTurnover() {
        assertThat(SSReportFactory.findVatVoucherError(voucher(debet(1650, "0")))).contains(ZERO);
    }

    @Test
    void rejectsVoucherWithOneOreDifference() {
        SSVoucher voucher = voucher(debet(2610, "1000.00"), credit(2650, "999.99"));

        assertThat(SSReportFactory.findVatVoucherError(voucher)).contains(NOT_BALANCED);
    }

    @Test
    void rejectsVoucherWhenSettlementAccountIsMissing() {
        SSVoucher voucher = voucher(
                debet(2610, "1000"),
                row(null, null, new BigDecimal("1000")));

        assertThat(SSReportFactory.findVatVoucherError(voucher)).contains(NOT_BALANCED);
    }

    @ParameterizedTest
    @ValueSource(strings = {NOT_BALANCED, ZERO})
    void errorDialogTextsCanBeFormattedWithDebetAndCreditSums(String key) {
        String message = String.format(SSBundle.getBundle().getString(key + ".message"),
                new BigDecimal("10.00"), new BigDecimal("9.00"));

        assertThat(message).startsWith("<html>Momsrapporten kan inte konteras");
        assertThat(SSBundle.getBundle().getString(key + ".title")).isNotBlank();
    }

    private static SSVoucher voucher(SSVoucherRow... rows) {
        SSVoucher voucher = new SSVoucher();
        for (SSVoucherRow row : rows) {
            voucher.addVoucherRow(row);
        }
        return voucher;
    }

    private static SSVoucherRow debet(int account, String amount) {
        return row(new SSAccount(account), new BigDecimal(amount), null);
    }

    private static SSVoucherRow credit(int account, String amount) {
        return row(new SSAccount(account), null, new BigDecimal(amount));
    }

    private static SSVoucherRow row(SSAccount account, BigDecimal debet, BigDecimal credit) {
        SSVoucherRow row = new SSVoucherRow();
        row.setAccount(account);
        row.setDebet(debet);
        row.setCredit(credit);
        return row;
    }
}
