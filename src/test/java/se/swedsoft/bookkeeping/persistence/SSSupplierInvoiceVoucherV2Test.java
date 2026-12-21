package se.swedsoft.bookkeeping.persistence;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import se.swedsoft.bookkeeping.calc.math.SSVoucherMath;
import se.swedsoft.bookkeeping.data.SSAccount;
import se.swedsoft.bookkeeping.data.SSAccountPlan;
import se.swedsoft.bookkeeping.data.SSNewAccountingYear;
import se.swedsoft.bookkeeping.data.SSNewCompany;
import se.swedsoft.bookkeeping.data.SSSupplierCreditInvoice;
import se.swedsoft.bookkeeping.data.SSSupplierInvoice;
import se.swedsoft.bookkeeping.data.SSSupplierInvoiceRow;
import se.swedsoft.bookkeeping.data.SSVoucher;
import se.swedsoft.bookkeeping.data.SSVoucherRow;
import se.swedsoft.bookkeeping.data.system.SSDB;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.LocalDate;
import java.util.LinkedList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests for currency conversion and rounding in supplier invoice and supplier credit invoice vouchers.
 */
@Tag("integration")
class SSSupplierInvoiceVoucherV2Test {

    private static final String JDBC_URL = "jdbc:hsqldb:mem:fribok_test_v2_supplier_invoice_voucher";

    private static final BigDecimal RATE = new BigDecimal("10.5555");

    private static Connection connection;

    @BeforeAll
    static void setupV2Schema() throws Exception {
        System.setProperty("fribok.schema.version", "v2");

        Class.forName("org.hsqldb.jdbcDriver");
        connection = DriverManager.getConnection(JDBC_URL, "sa", "");

        se.swedsoft.bookkeeping.data.system.SSSystemConfigContext.startupLocal(connection);

        SSNewCompany company = new SSNewCompany();
        company.setName("V2 Supplier Invoice Voucher Test AB");
        se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.addCompany(company);
        SSDB.getInstance().setCurrentCompany(company);

        SSNewAccountingYear year = new SSNewAccountingYear();
        year.setLocalFrom(LocalDate.of(2025, 1, 1));
        year.setLocalTo(LocalDate.of(2025, 12, 31));

        SSAccountPlan accountPlan = new SSAccountPlan("BAS");
        List<SSAccount> accounts = new LinkedList<>();
        for (int accountNumber : new int[] {2440, 2641, 3740, 4010, 4011, 6570}) {
            accounts.add(new SSAccount(accountNumber));
        }
        accountPlan.setAccounts(accounts);
        year.setAccountPlan(accountPlan);

        se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.addAccountingYear(year);
        SSDB.getInstance().setCurrentYear(year);

        Repositories.init(SSDB.getInstance());
    }

    @AfterAll
    static void teardownV2Schema() throws Exception {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } finally {
            System.clearProperty("fribok.schema.version");
        }
    }

    @BeforeEach
    void clearCaches() {
        se.swedsoft.bookkeeping.data.system.SSEventTriggerSyncContext.clearCachedLists();
        SSDB.getInstance().getCurrentYear();
    }

    @Test
    void foreignCurrencyVoucherRoundsEachRowAndBalancesExactly() {
        SSVoucher voucher = supplierInvoice(RATE).generateVoucher();

        assertVoucherRowsHaveMaxTwoDecimals(voucher);
        assertVoucherBalances(voucher);
        // Rows 2 x 351.81 + tax 175.96 = 879.58, supplier debt 83.33 x 10.5555 = 879.59
        assertThat(debetFor(voucher, 4010)).isEqualByComparingTo("351.81");
        assertThat(debetFor(voucher, 4011)).isEqualByComparingTo("351.81");
        assertThat(debetFor(voucher, 2641)).isEqualByComparingTo("175.96");
        assertThat(creditFor(voucher, 2440)).isEqualByComparingTo("879.59");
        assertThat(debetFor(voucher, 3740)).isEqualByComparingTo("0.01");
    }

    @Test
    void foreignCurrencyVoucherWithCorrectionRowsBalancesExactly() {
        SSSupplierInvoice invoice = supplierInvoice(RATE);
        SSVoucher correction = new SSVoucher();
        correction.addVoucherRow(new SSAccount(6570), new BigDecimal("1.11"), null);
        invoice.setCorrection(correction);

        SSVoucher voucher = invoice.generateVoucher();

        assertVoucherRowsHaveMaxTwoDecimals(voucher);
        assertVoucherBalances(voucher);
        assertThat(debetFor(voucher, 6570)).isEqualByComparingTo("11.72");
        // Supplier debt (83.33 + 1.11) x 10.5555 = 891.31
        assertThat(creditFor(voucher, 2440)).isEqualByComparingTo("891.31");
    }

    @Test
    void voucherWithoutCurrencyRateKeepsInvoiceAmounts() {
        SSVoucher voucher = supplierInvoice(null).generateVoucher();

        assertVoucherBalances(voucher);
        assertThat(debetFor(voucher, 4010)).isEqualByComparingTo("33.33");
        assertThat(creditFor(voucher, 2440)).isEqualByComparingTo("83.33");
        assertThat(voucher.getRows()).noneMatch(voucherRow -> Integer.valueOf(3740).equals(voucherRow.getAccountNr()));
    }

    @Test
    void creditInvoiceVoucherRoundsEachRowAndBalancesExactly() {
        SSSupplierCreditInvoice credit = new SSSupplierCreditInvoice(supplierInvoice(RATE));
        credit.setNumber(9002);

        SSVoucher voucher = credit.generateVoucher();

        assertVoucherRowsHaveMaxTwoDecimals(voucher);
        assertVoucherBalances(voucher);
        assertThat(creditFor(voucher, 4010)).isEqualByComparingTo("351.81");
        assertThat(debetFor(voucher, 2440)).isEqualByComparingTo("879.59");
        assertThat(creditFor(voucher, 3740)).isEqualByComparingTo("0.01");
    }

    @Test
    void roundedDebetMinusCreditSumDetectsDifferenceHiddenByUnroundedRows() {
        SSVoucher voucher = new SSVoucher();
        voucher.addVoucherRow(new SSAccount(4010), new BigDecimal("351.814815"), null);
        voucher.addVoucherRow(new SSAccount(4011), new BigDecimal("351.814815"), null);
        voucher.addVoucherRow(new SSAccount(2641), new BigDecimal("175.960185"), null);
        voucher.addVoucherRow(new SSAccount(2440), null, new BigDecimal("879.589815"));

        assertThat(SSVoucherMath.getDebetMinusCreditSum(voucher)).isEqualByComparingTo("0");
        assertThat(SSVoucherMath.getRoundedDebetMinusCreditSum(voucher)).isEqualByComparingTo("-0.01");
    }

    private static SSSupplierInvoice supplierInvoice(BigDecimal currencyRate) {
        SSSupplierInvoice invoice = new SSSupplierInvoice();
        invoice.setNumber(9001);
        invoice.setLocalDate(LocalDate.of(2025, 7, 15));
        invoice.setCurrencyRate(currencyRate);
        invoice.setTaxSum(new BigDecimal("16.67"));
        invoice.setRoundingSum(BigDecimal.ZERO);
        invoice.getRows().add(row(4010));
        invoice.getRows().add(row(4011));
        return invoice;
    }

    private static SSSupplierInvoiceRow row(int accountNumber) {
        SSSupplierInvoiceRow row = new SSSupplierInvoiceRow();
        row.setQuantity(10);
        row.setUnitprice(new BigDecimal("33.33"));
        row.setAccount(new SSAccount(accountNumber));
        return row;
    }

    private static void assertVoucherRowsHaveMaxTwoDecimals(SSVoucher voucher) {
        for (SSVoucherRow voucherRow : voucher.getRows()) {
            for (BigDecimal amount : new BigDecimal[] {voucherRow.getDebet(), voucherRow.getCredit()}) {
                if (amount != null) {
                    assertThat(amount.stripTrailingZeros().scale()).isLessThanOrEqualTo(2);
                }
            }
        }
    }

    private static void assertVoucherBalances(SSVoucher voucher) {
        assertThat(totalDebet(voucher)).isEqualByComparingTo(totalCredit(voucher));
    }

    private static BigDecimal totalDebet(SSVoucher voucher) {
        return voucher.getRows().stream()
                .map(SSVoucherRow::getDebet)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal totalCredit(SSVoucher voucher) {
        return voucher.getRows().stream()
                .map(SSVoucherRow::getCredit)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal debetFor(SSVoucher voucher, int accountNumber) {
        return voucher.getRows().stream()
                .filter(voucherRow -> Integer.valueOf(accountNumber).equals(voucherRow.getAccountNr()))
                .map(SSVoucherRow::getDebet)
                .filter(java.util.Objects::nonNull)
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing debit row for account " + accountNumber));
    }

    private static BigDecimal creditFor(SSVoucher voucher, int accountNumber) {
        return voucher.getRows().stream()
                .filter(voucherRow -> Integer.valueOf(accountNumber).equals(voucherRow.getAccountNr()))
                .map(SSVoucherRow::getCredit)
                .filter(java.util.Objects::nonNull)
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing credit row for account " + accountNumber));
    }
}
