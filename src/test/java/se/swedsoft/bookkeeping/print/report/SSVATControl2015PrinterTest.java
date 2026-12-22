package se.swedsoft.bookkeeping.print.report;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import se.swedsoft.bookkeeping.data.SSAccount;
import se.swedsoft.bookkeeping.data.SSAccountPlan;
import se.swedsoft.bookkeeping.data.SSNewAccountingYear;
import se.swedsoft.bookkeeping.data.SSVoucher;
import se.swedsoft.bookkeeping.data.SSVoucherRow;
import se.swedsoft.bookkeeping.data.system.SSAccountingContext;
import se.swedsoft.bookkeeping.testsupport.system.SSV2DatabaseFixture;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

@Tag("integration")
class SSVATControl2015PrinterTest {

    private static final SSAccount BANK = account(1930, null);
    private static final SSAccount R1 = account(1650, "R1");
    private static final SSAccount R2 = account(2650, "R2");
    private static final SSAccount OUTGOING_VAT = account(2610, "10");
    private static final SSAccount INCOMING_VAT = account(2640, "48");
    private static final SSAccount ROUNDING = account(3740, "A");

    private Connection connection;
    private SSNewAccountingYear year;

    @BeforeEach
    void setUp() throws Exception {
        connection = SSV2DatabaseFixture.openDatabase(
                "jdbc:hsqldb:mem:vat-control-" + System.nanoTime() + ";sql.syntax_mys=true");
        Integer companyId = SSV2DatabaseFixture.createCompany(connection, "Testbolaget");
        SSV2DatabaseFixture.setCurrentCompany(companyId, "Testbolaget");
        year = SSV2DatabaseFixture.createAndSetCurrentYear(
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        year.setAccountPlan(accountPlan());
        SSAccountingContext.updateAccountingYear(year);
    }

    @AfterEach
    void tearDown() throws Exception {
        SSV2DatabaseFixture.clearState();
        SSV2DatabaseFixture.closeDatabase(connection);
    }

    @Test
    void settlesVatToPayOnR2AndRoundingOnA() {
        addVoucher(BANK, OUTGOING_VAT, "1000.40");

        SSVoucher voucher = vatVoucher(R1);

        assertThat(rowSummaries(voucher)).containsExactlyInAnyOrder(
                "2610|1000.4|-", "2650|-|1000", "3740|-|0.4");
    }

    @Test
    void settlesVatToGetBackOnR1() {
        addVoucher(INCOMING_VAT, BANK, "500");

        SSVoucher voucher = vatVoucher(R1);

        assertThat(rowSummaries(voucher)).containsExactlyInAnyOrder("2640|-|500", "1650|500|-");
    }

    @Test
    void voucherCanBeSavedWithoutR1AccountWhenVatCancelsOut() {
        addVoucher(BANK, OUTGOING_VAT, "1000");
        addVoucher(INCOMING_VAT, BANK, "1000");

        SSVoucher voucher = vatVoucher(null);
        voucher.setSeries("M");
        voucher.setNumber(1);
        SSAccountingContext.addVoucher(voucher, true);

        SSVoucher saved = SSAccountingContext.getVoucher(voucher).orElseThrow();
        assertThat(rowSummaries(saved)).containsExactlyInAnyOrder("2610|1000|-", "2640|-|1000");
    }

    @Test
    void voucherWithoutVatHasNoRowsAndCanStillBePrinted() {
        SSVoucher voucher = vatVoucher(R1);

        assertThat(voucher.getRows()).isEmpty();
        SSVoucherPrinter printer = new SSVoucherPrinter(voucher, "Test", R1, R2, ROUNDING);
        assertThatCode(printer::generateReport).doesNotThrowAnyException();
        assertThat(printer.getPrinter().getPages()).isNotEmpty();
    }

    private SSVoucher vatVoucher(SSAccount accountR1) {
        return new SSVATControl2015Printer(year, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 31), 1)
                .getVoucher(accountR1, R2, ROUNDING);
    }

    private static void addVoucher(SSAccount debetAccount, SSAccount creditAccount, String amount) {
        SSVoucher voucher = new SSVoucher();
        voucher.setLocalDate(LocalDate.of(2025, 1, 15));
        voucher.setDescription("Test");
        voucher.addVoucherRow(debetAccount, new BigDecimal(amount), null);
        voucher.addVoucherRow(creditAccount, null, new BigDecimal(amount));
        SSAccountingContext.addVoucher(voucher, false);
    }

    private static List<String> rowSummaries(SSVoucher voucher) {
        return voucher.getRows().stream().map(SSVATControl2015PrinterTest::rowSummary).toList();
    }

    private static String rowSummary(SSVoucherRow row) {
        return row.getAccountNr() + "|" + amountText(row.getDebet()) + "|" + amountText(row.getCredit());
    }

    private static String amountText(BigDecimal amount) {
        return amount == null ? "-" : amount.stripTrailingZeros().toPlainString();
    }

    private static SSAccountPlan accountPlan() {
        SSAccountPlan plan = new SSAccountPlan();
        for (SSAccount account : List.of(BANK, R1, R2, OUTGOING_VAT, INCOMING_VAT, ROUNDING)) {
            plan.addAccount(account);
        }
        return plan;
    }

    private static SSAccount account(int number, String vatCode) {
        SSAccount account = new SSAccount(number);
        account.setDescription("Konto " + number);
        account.setVATCode(vatCode);
        return account;
    }
}
