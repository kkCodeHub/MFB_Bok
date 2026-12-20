package se.swedsoft.bookkeeping.persistence;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import se.swedsoft.bookkeeping.calc.math.SSInvoiceMath;
import se.swedsoft.bookkeeping.data.SSInvoice;
import se.swedsoft.bookkeeping.data.SSNewAccountingYear;
import se.swedsoft.bookkeeping.data.SSNewCompany;
import se.swedsoft.bookkeeping.data.SSAccount;
import se.swedsoft.bookkeeping.data.SSCreditInvoice;
import se.swedsoft.bookkeeping.data.SSVoucher;
import se.swedsoft.bookkeeping.data.SSVoucherRow;
import se.swedsoft.bookkeeping.data.base.SSSaleRow;
import se.swedsoft.bookkeeping.data.common.SSDefaultAccount;
import se.swedsoft.bookkeeping.data.common.SSInvoiceType;
import se.swedsoft.bookkeeping.data.common.SSTaxCode;
import se.swedsoft.bookkeeping.data.common.SSUnit;
import se.swedsoft.bookkeeping.data.system.SSDB;
import se.swedsoft.bookkeeping.gui.invoice.util.SSInterestInvoiceTableModel;
import se.swedsoft.bookkeeping.persistence.v2.V2InvoiceRepository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Integration tests for invoice repository wiring in schema V2.
 */
@Tag("integration")
class SSInvoiceV2RepositoryTest {

    private static final String JDBC_URL = "jdbc:hsqldb:mem:fribok_test_v2_invoice_repo";

    private static Connection connection;

    @BeforeAll
    static void setupV2Schema() throws Exception {
        System.setProperty("fribok.schema.version", "v2");

        Class.forName("org.hsqldb.jdbcDriver");
        connection = DriverManager.getConnection(JDBC_URL, "sa", "");

        se.swedsoft.bookkeeping.data.system.SSSystemConfigContext.startupLocal(connection);

        Integer companyId = createCompany("V2 Invoice Repo Test AB");
        SSNewCompany company = new SSNewCompany();
        company.setId(companyId);
        company.setName("V2 Invoice Repo Test AB");
        SSDB.getInstance().setCurrentCompany(company);

        SSNewAccountingYear year = new SSNewAccountingYear();
        year.setLocalFrom(LocalDate.of(2025, 1, 1));
        year.setLocalTo(LocalDate.of(2025, 12, 31));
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
    void repositoriesInitUsesV2InvoiceRepository() {
        assertThat(Repositories.isSchemaV2()).isTrue();
        assertThat(Repositories.invoices()).isInstanceOf(V2InvoiceRepository.class);
    }

    @Test
    void addAndFetchInvoiceViaRepository() {
        SSInvoice invoice = invoice("INV-REPO-CUST-001", "Repo Invoice Customer AB");
        invoice.setPrintSwish(true);
        invoice.setPrintSubtext(false);
        invoice.setFileSubtext("repo-subtext.txt");
        invoice.setSubtextSize(32);
        invoice.getRows().add(invoiceRow("P-INV-REPO-001", "Repo row", new BigDecimal("1250.00"), 2, 3010));

        Repositories.invoices().add(invoice);
        assertThat(invoice.getNumber()).isGreaterThan(0);

        se.swedsoft.bookkeeping.data.system.SSEventTriggerSyncContext.clearCachedLists();
        Optional<SSInvoice> fetched = Repositories.invoices().findByInvoice(invoice);
        assertThat(fetched).isPresent();
        assertThat(fetched.get().getCustomerName()).isEqualTo("Repo Invoice Customer AB");
        assertThat(fetched.get().isPrintSwish()).isTrue();
        assertThat(fetched.get().isPrintSubtext()).isFalse();
        assertThat(fetched.get().getFileSubtext()).isEqualTo("repo-subtext.txt");
        assertThat(fetched.get().getSubtextSize()).isEqualTo(32);
        assertThat(fetched.get().getRows()).hasSize(1);
        assertThat(fetched.get().getRows().get(0).getDescription()).isEqualTo("Repo row");

        Repositories.invoices().delete(fetched.get());
    }

    @Test
    void updateAndDeleteInvoiceViaRepository() {
        SSInvoice invoice = invoice("INV-REPO-CUST-002", "Before Invoice Repo Update");
        invoice.getRows().add(invoiceRow("P-INV-REPO-002", "Before update row", new BigDecimal("100.00"), 1, 3010));
        Repositories.invoices().add(invoice);

        se.swedsoft.bookkeeping.data.system.SSEventTriggerSyncContext.clearCachedLists();
        Optional<SSInvoice> fetched = Repositories.invoices().findByInvoice(invoice);
        assertThat(fetched).isPresent();

        SSInvoice updatedInvoice = fetched.get();
        updatedInvoice.setCustomerName("After Invoice Repo Update");
        updatedInvoice.setText("Updated invoice text via repository");
        updatedInvoice.setLocalDueDate(LocalDate.of(2025, 9, 1));
        updatedInvoice.getRows().clear();
        updatedInvoice.getRows().add(invoiceRow("P-INV-REPO-003", "After update row", new BigDecimal("750.00"), 3, 3041));
        Repositories.invoices().update(updatedInvoice);

        se.swedsoft.bookkeeping.data.system.SSEventTriggerSyncContext.clearCachedLists();
        Optional<SSInvoice> updated = Repositories.invoices().findByInvoice(invoice);
        assertThat(updated).isPresent();
        assertThat(updated.get().getCustomerName()).isEqualTo("After Invoice Repo Update");
        assertThat(updated.get().getText()).isEqualTo("Updated invoice text via repository");
        assertThat(updated.get().getLocalDueDate()).isEqualTo(LocalDate.of(2025, 9, 1));
        assertThat(updated.get().getRows()).hasSize(1);
        assertThat(updated.get().getRows().get(0).getDescription()).isEqualTo("After update row");

        Integer number = updated.get().getNumber();
        Repositories.invoices().delete(updated.get());
        se.swedsoft.bookkeeping.data.system.SSEventTriggerSyncContext.clearCachedLists();
        List<SSInvoice> all = Repositories.invoices().findAll();
        assertThat(all).extracting(SSInvoice::getNumber).doesNotContain(number);
    }

    @Test
    void cancelledFlagPersistsAcrossFindByInvoiceAndFindAll() {
        SSInvoice invoice = invoice("INV-REPO-CUST-003", "Cancelled Invoice Repo Test");
        invoice.getRows().add(invoiceRow("P-INV-REPO-004", "Cancelled row", new BigDecimal("200.00"), 1, 3010));
        Repositories.invoices().add(invoice);

        assertThat(loadCancelledFlag(invoice.getNumber())).isFalse();

        invoice.setCancelled();
        Repositories.invoices().update(invoice);

        se.swedsoft.bookkeeping.data.system.SSEventTriggerSyncContext.clearCachedLists();
        Optional<SSInvoice> fetched = Repositories.invoices().findByInvoice(invoice);
        assertThat(fetched).isPresent();
        assertThat(fetched.get().isCancelled()).isTrue();

        se.swedsoft.bookkeeping.data.system.SSEventTriggerSyncContext.clearCachedLists();
        List<SSInvoice> all = Repositories.invoices().findAll();
        Optional<SSInvoice> fromAll = all.stream()
                .filter(iInvoice -> invoice.getNumber().equals(iInvoice.getNumber()))
                .findFirst();
        assertThat(fromAll).isPresent();
        assertThat(fromAll.get().isCancelled()).isTrue();
        assertThat(loadCancelledFlag(invoice.getNumber())).isTrue();

        Repositories.invoices().delete(invoice);
    }

    @Test
    void cancellingInvoiceDoesNotCreateAdditionalHistoryRows() {
        SSInvoice invoice = invoice("INV-REPO-CUST-004", "Cancel Without History Rows");
        invoice.getRows().add(invoiceRow("P-INV-REPO-005", "Original row", new BigDecimal("300.00"), 2, 3010));
        Repositories.invoices().add(invoice);

        int rowCountBefore = countInvoiceRows(invoice.getNumber());
        int invoiceRecordsBefore = countInvoiceRecords(invoice.getNumber());
        assertThat(invoiceRecordsBefore).isEqualTo(1);

        invoice.setCancelled();
        Repositories.invoices().update(invoice);

        int rowCountAfter = countInvoiceRows(invoice.getNumber());
        int invoiceRecordsAfter = countInvoiceRecords(invoice.getNumber());
        assertThat(rowCountAfter).isEqualTo(rowCountBefore);
        assertThat(invoiceRecordsAfter).isEqualTo(1);

        Repositories.invoices().delete(invoice);
    }

    @Test
    void journalNumberAndVoucherReferencePersistOnInvoice() {
        SSVoucher voucher = new SSVoucher();
        voucher.setDescription("Invoice journal voucher");
        voucher.setLocalDate(LocalDate.of(2025, 8, 31));
        Repositories.vouchers().addWithAutoNumber(voucher);

        SSInvoice invoice = invoice("INV-REPO-CUST-005", "Journal Tracking Invoice");
        invoice.setJournalNumbers("FA12345");
        invoice.setVoucher(voucher);
        invoice.setEntered();
        invoice.getRows().add(invoiceRow("P-INV-REPO-006", "Journal row", new BigDecimal("500.00"), 1, 3010));

        Repositories.invoices().add(invoice);

        se.swedsoft.bookkeeping.data.system.SSEventTriggerSyncContext.clearCachedLists();
        Optional<SSInvoice> fetched = Repositories.invoices().findByInvoice(invoice);
        assertThat(fetched).isPresent();
        assertThat(fetched.get().getJournalNumbers()).isEqualTo("FA12345");
        assertThat(fetched.get().isEntered()).isTrue();
        assertThat(fetched.get().getVoucher()).isNotNull();
        assertThat(fetched.get().getVoucher().getNumber()).isEqualTo(voucher.getNumber());

        Repositories.invoices().delete(fetched.get());
        Repositories.vouchers().delete(voucher);
    }

    @Test
    void interestInvoicePersistsOriginInvoiceNumber() {
        SSInvoice originInvoice = invoice("INV-REPO-CUST-006", "Origin Invoice");
        originInvoice.setType(SSInvoiceType.NORMAL);
        originInvoice.getRows().add(invoiceRow("P-INV-REPO-007", "Origin row", new BigDecimal("220.00"), 1, 3010));
        Repositories.invoices().add(originInvoice);

        SSInvoice interestInvoice = invoice("INV-REPO-CUST-007", "Interest Invoice");
        interestInvoice.setType(SSInvoiceType.INTEREST);
        interestInvoice.setOriginInvoiceNumber(originInvoice.getNumber());
        interestInvoice.getRows().add(invoiceRow("P-INV-REPO-008", "Interest row", new BigDecimal("40.00"), 1, 3041));

        Repositories.invoices().add(interestInvoice);

        se.swedsoft.bookkeeping.data.system.SSEventTriggerSyncContext.clearCachedLists();
        Optional<SSInvoice> fetched = Repositories.invoices().findByInvoice(interestInvoice);

        assertThat(fetched).isPresent();
        assertThat(fetched.get().getType()).isEqualTo(SSInvoiceType.INTEREST);
        assertThat(fetched.get().getOriginInvoiceNumber()).isEqualTo(originInvoice.getNumber());

        Repositories.invoices().delete(fetched.get());
        Repositories.invoices().delete(originInvoice);
    }

    @Test
    void deletingInterestInvoiceClearsOriginInvoiceInterestFlag() {
        SSInvoice originInvoice = invoice("INV-REPO-CUST-008", "Origin Invoice With Interest Flag");
        originInvoice.setType(SSInvoiceType.NORMAL);
        originInvoice.setInterestInvoiced(true);
        originInvoice.getRows().add(invoiceRow("P-INV-REPO-010", "Origin row", new BigDecimal("180.00"), 1, 3010));
        Repositories.invoices().add(originInvoice);

        SSInvoice interestInvoice = invoice("INV-REPO-CUST-009", "Interest Invoice To Delete");
        interestInvoice.setType(SSInvoiceType.INTEREST);
        interestInvoice.setOriginInvoiceNumber(originInvoice.getNumber());
        interestInvoice.getRows().add(invoiceRow("P-INV-REPO-011", "Interest row", new BigDecimal("24.00"), 1, 3041));
        Repositories.invoices().add(interestInvoice);

        Integer originNumber = originInvoice.getNumber();
        Repositories.invoices().delete(interestInvoice);

        se.swedsoft.bookkeeping.data.system.SSEventTriggerSyncContext.clearCachedLists();
        Optional<SSInvoice> refreshedOrigin = Repositories.invoices().findByInvoice(originInvoice);
        assertThat(refreshedOrigin).isPresent();
        assertThat(refreshedOrigin.get().isInterestInvoiced()).isFalse();
        assertThat(loadInterestFlag(originNumber)).isFalse();

        Repositories.invoices().delete(originInvoice);
    }

    @Test
    void addRejectsInterestInvoiceWithoutOriginInvoiceNumber() {
        SSInvoice interestInvoice = invoice("INV-REPO-CUST-010", "Interest Without Origin");
        interestInvoice.setType(SSInvoiceType.INTEREST);
        interestInvoice.setOriginInvoiceNumber(null);

        assertThatThrownBy(() -> Repositories.invoices().add(interestInvoice))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("requires origin invoice number");
    }

    @Test
    void addRejectsOriginInvoiceNumberForNonInterestInvoice() {
        SSInvoice normalInvoice = invoice("INV-REPO-CUST-009", "Normal With Origin");
        normalInvoice.setType(SSInvoiceType.NORMAL);
        normalInvoice.setOriginInvoiceNumber(12345);

        assertThatThrownBy(() -> Repositories.invoices().add(normalInvoice))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Only interest invoices may reference origin invoice number");
    }

    @Test
    void interestInvoiceTableModelCreatesInterestInvoiceWithOriginLink() {
        SSInvoice sourceInvoice = invoice("INV-REPO-CUST-010", "Interest Source Invoice");
        sourceInvoice.setType(SSInvoiceType.NORMAL);
        sourceInvoice.setInterestInvoiced(false);
        sourceInvoice.getRows().add(invoiceRow("P-INV-REPO-009", "Source row", new BigDecimal("600.00"), 1, 3010));
        Repositories.invoices().add(sourceInvoice);

        SSAccount account = new SSAccount(3041);
        account.setDescription("Ränteintäkter");
        SSInterestInvoiceTableModel model = new SSInterestInvoiceTableModel(List.of(sourceInvoice));

        List<SSInvoice> interestInvoices = model.getInterestInvoices("Ränta", account, new int[] {0});

        assertThat(interestInvoices).hasSize(1);
        SSInvoice interestInvoice = interestInvoices.get(0);
        assertThat(interestInvoice.getType()).isEqualTo(SSInvoiceType.INTEREST);
        assertThat(interestInvoice.getOriginInvoiceNumber()).isEqualTo(sourceInvoice.getNumber());

        Optional<SSInvoice> updatedSource = Repositories.invoices().findByInvoice(sourceInvoice);
        assertThat(updatedSource).isPresent();
        assertThat(updatedSource.get().isInterestInvoiced()).isTrue();

        Repositories.invoices().delete(sourceInvoice);
    }

    @Test
    void interestInvoiceVoucherUsesCustomerClaimAsDebit() {
        SSInvoice interestInvoice = invoice("INV-REPO-CUST-011", "Interest Voucher Invoice");
        interestInvoice.setType(SSInvoiceType.INTEREST);
        interestInvoice.setOriginInvoiceNumber(1000);
        interestInvoice.setCurrencyRate(BigDecimal.ONE);

        SSSaleRow row = new SSSaleRow();
        row.setDescription("Interest");
        row.setTaxCode(SSTaxCode.TAXRATE_0);
        row.setQuantity(10);
        row.setUnitprice(new BigDecimal("123.45"));
        row.setAccountNr(8311);
        interestInvoice.setRows(row);

        SSVoucher voucher = interestInvoice.generateVoucher();

        Integer customerClaimAccount = SSDefaultAccount.CustomerClaim.getDefaultAccountNumber();

        SSVoucherRow debitRow = voucher.getRows().stream()
                .filter(voucherRow -> customerClaimAccount.equals(voucherRow.getAccountNr()))
                .filter(voucherRow -> voucherRow.getDebet() != null)
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing customer-claim debit row for interest invoice"));

        assertThat(debitRow.getDebet()).isEqualByComparingTo(SSInvoiceMath.getTotalSum(interestInvoice));
        assertThat(debitRow.getAccountNr()).isEqualTo(customerClaimAccount);
    }

    @Test
    void foreignCurrencyVoucherRoundsTotalInCompanyCurrency() {
        SSInvoice invoice = currencyInvoice(new BigDecimal("10.50"));

        SSVoucher voucher = invoice.generateVoucher();

        // Rows 108.47 + 74.66 = 183.13 SEK, tax 27.12 + 8.96 SEK -> 219.21 SEK, rounded to 219 in company currency
        assertThat(customerClaimDebit(voucher)).isEqualByComparingTo("219");
        // Without default accounts the tax and rounding rows share one row: 27.12 + 8.96 - 0.21
        assertVoucherRowAmount(voucher, "35.87");
        assertVoucherBalances(voucher);
    }

    @Test
    void foreignCurrencyVoucherKeepsUnroundedTotalWhenRoundingIsOff() {
        SSNewCompany company = SSDB.getInstance().getCurrentCompany();
        boolean previousRoundingOff = company.isRoundingOff();
        company.setRoundingOff(true);
        try {
            SSInvoice invoice = currencyInvoice(new BigDecimal("10.50"));

            SSVoucher voucher = invoice.generateVoucher();

            assertThat(customerClaimDebit(voucher)).isEqualByComparingTo("219.21");
            assertVoucherBalances(voucher);
        } finally {
            company.setRoundingOff(previousRoundingOff);
        }
    }

    @Test
    void voucherWithoutCurrencyRateMatchesInvoiceTotalSum() {
        SSInvoice invoice = currencyInvoice(null);

        SSVoucher voucher = invoice.generateVoucher();

        assertThat(customerClaimDebit(voucher)).isEqualByComparingTo(SSInvoiceMath.getTotalSum(invoice));
        assertVoucherBalances(voucher);
    }

    @Test
    void creditInvoiceVoucherConvertsRowsToCompanyCurrency() {
        SSCreditInvoice credit = new SSCreditInvoice(currencyInvoice(new BigDecimal("10.50")));

        SSVoucher voucher = credit.generateVoucher();

        BigDecimal row3010 = debetFor(voucher, 3010);
        BigDecimal row3011 = debetFor(voucher, 3011);
        assertThat(row3010).isEqualByComparingTo("108.47");
        assertThat(row3011).isEqualByComparingTo("74.66");
        assertVoucherBalances(voucher);
    }

    @Test
    void foreignCurrencyVoucherContainsOnlyTwoDecimalAmountsAndBalancesExactly() {
        SSInvoice invoice = threeRowSameTaxInvoice(new BigDecimal("10.50"));

        SSVoucher voucher = invoice.generateVoucher();

        assertVoucherRowsHaveMaxTwoDecimals(voucher);
        assertVoucherBalances(voucher);
    }

    @Test
    void taxIsRoundedPerTaxCodeOnRoundedRowSums() {
        SSNewCompany company = SSDB.getInstance().getCurrentCompany();
        boolean previousRoundingOff = company.isRoundingOff();
        company.setRoundingOff(true);
        try {
            SSVoucher voucher = threeRowSameTaxInvoice(new BigDecimal("10.50")).generateVoucher();

            // Rows 3 x 3.47 = 10.41, tax 25% of 10.41 = 2.6025 -> 2.60 (per row it would be 3 x 0.87 = 2.61)
            assertThat(customerClaimDebit(voucher)).isEqualByComparingTo("13.01");
            assertVoucherBalances(voucher);
        } finally {
            company.setRoundingOff(previousRoundingOff);
        }
    }

    @Test
    void creditInvoiceVoucherContainsOnlyTwoDecimalAmountsAndBalancesExactly() {
        SSCreditInvoice credit = new SSCreditInvoice(threeRowSameTaxInvoice(new BigDecimal("10.50")));

        SSVoucher voucher = credit.generateVoucher();

        assertVoucherRowsHaveMaxTwoDecimals(voucher);
        assertVoucherBalances(voucher);
    }

    @Test
    void periodicInvoiceCopyVoucherContainsOnlyTwoDecimalAmountsAndBalancesExactly() {
        SSInvoice template = threeRowSameTaxInvoice(new BigDecimal("10.50"));

        SSVoucher voucher = new SSInvoice(template).generateVoucher();

        assertVoucherRowsHaveMaxTwoDecimals(voucher);
        assertVoucherBalances(voucher);
    }

    @Test
    void taxFreeForeignCurrencyVoucherBalancesWithoutTaxRows() {
        SSInvoice invoice = threeRowSameTaxInvoice(new BigDecimal("10.50"));
        invoice.setTaxFree(true);

        SSVoucher voucher = invoice.generateVoucher();

        assertThat(customerClaimDebit(voucher)).isEqualByComparingTo("10");
        assertVoucherRowsHaveMaxTwoDecimals(voucher);
        assertVoucherBalances(voucher);
    }

    private static void assertVoucherRowAmount(SSVoucher voucher, String amount) {
        BigDecimal expected = new BigDecimal(amount);
        assertThat(voucher.getRows()).anySatisfy(voucherRow -> assertThat(
                voucherRow.getCredit() != null ? voucherRow.getCredit() : voucherRow.getDebet())
                .isEqualByComparingTo(expected));
    }

    private static SSInvoice threeRowSameTaxInvoice(BigDecimal currencyRate) {
        SSInvoice invoice = invoice("INV-REPO-CUST-013", "Rounding Voucher Invoice");
        invoice.setType(SSInvoiceType.NORMAL);
        invoice.setCurrencyRate(currencyRate);
        for (int i = 0; i < 3; i++) {
            SSSaleRow row = new SSSaleRow();
            row.setDescription("Row " + i);
            row.setTaxCode(SSTaxCode.TAXRATE_1);
            row.setQuantity(10);
            row.setUnitprice(new BigDecimal("0.33"));
            row.setAccount(new SSAccount(3010 + i));
            invoice.getRows().add(row);
        }
        return invoice;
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

    private static BigDecimal debetFor(SSVoucher voucher, int accountNumber) {
        return voucher.getRows().stream()
                .filter(voucherRow -> Integer.valueOf(accountNumber).equals(voucherRow.getAccountNr()))
                .map(SSVoucherRow::getDebet)
                .filter(java.util.Objects::nonNull)
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing debit row for account " + accountNumber));
    }

    private static SSInvoice currencyInvoice(BigDecimal currencyRate) {
        SSInvoice invoice = invoice("INV-REPO-CUST-012", "Currency Voucher Invoice");
        invoice.setType(SSInvoiceType.NORMAL);
        invoice.setCurrencyRate(currencyRate);

        SSSaleRow row1 = new SSSaleRow();
        row1.setDescription("Tax 1 row");
        row1.setTaxCode(SSTaxCode.TAXRATE_1);
        row1.setQuantity(10);
        row1.setUnitprice(new BigDecimal("10.33"));
        row1.setAccount(new SSAccount(3010));

        SSSaleRow row2 = new SSSaleRow();
        row2.setDescription("Tax 2 row");
        row2.setTaxCode(SSTaxCode.TAXRATE_2);
        row2.setQuantity(10);
        row2.setUnitprice(new BigDecimal("7.11"));
        row2.setAccount(new SSAccount(3011));

        invoice.getRows().add(row1);
        invoice.getRows().add(row2);
        return invoice;
    }

    private static BigDecimal customerClaimDebit(SSVoucher voucher) {
        Integer customerClaimAccount = SSDefaultAccount.CustomerClaim.getDefaultAccountNumber();
        return voucher.getRows().stream()
                .filter(voucherRow -> customerClaimAccount.equals(voucherRow.getAccountNr()))
                .map(SSVoucherRow::getDebet)
                .filter(java.util.Objects::nonNull)
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing customer-claim debit row"));
    }

    private static void assertVoucherBalances(SSVoucher voucher) {
        BigDecimal debet = BigDecimal.ZERO;
        BigDecimal credit = BigDecimal.ZERO;
        for (SSVoucherRow voucherRow : voucher.getRows()) {
            if (voucherRow.getDebet() != null) {
                debet = debet.add(voucherRow.getDebet());
            }
            if (voucherRow.getCredit() != null) {
                credit = credit.add(voucherRow.getCredit());
            }
        }
        assertThat(debet).isEqualByComparingTo(credit);
    }

    private static SSInvoice invoice(String customerNr, String customerName) {
        SSInvoice invoice = new SSInvoice();
        invoice.setCustomerNr(customerNr);
        invoice.setCustomerName(customerName);
        invoice.setLocalDate(LocalDate.of(2025, 7, 15));
        invoice.setLocalDueDate(LocalDate.of(2025, 8, 14));
        invoice.setCurrencyRate(new BigDecimal("10.50"));
        invoice.setType(SSInvoiceType.CASH);
        invoice.setText("Invoice text in repository test");
        invoice.setYourOrderNumber("ORDER-REPO-INV-001");
        return invoice;
    }

    private static SSSaleRow invoiceRow(String productNr, String description, BigDecimal unitPrice, int quantity,
                                        int accountNumber) {
        SSSaleRow row = new SSSaleRow();
        row.setProductNr(productNr);
        row.setDescription(description);
        row.setUnitprice(unitPrice);
        row.setQuantity(quantity);
        row.setUnit(new SSUnit("st", "st"));
        row.setTaxCode(SSTaxCode.TAXRATE_1);
        row.setAccountNr(accountNumber);
        row.setProjectNr("PRJ-1");
        row.setResultUnitNr("RES-1");
        return row;
    }

    private static Integer createCompany(String name) throws Exception {
        se.swedsoft.bookkeeping.data.SSNewCompany company = new se.swedsoft.bookkeeping.data.SSNewCompany();
        company.setName(name);
        se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.addCompany(company);
        return company.getId();
    }

    private static boolean loadCancelledFlag(Integer invoiceNumber) {
        Integer companyId = SSDB.getInstance().getCurrentCompany().getId();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT cancelled FROM tbl_invoice WHERE number=? AND companyid=?")) {
            statement.setObject(1, invoiceNumber);
            statement.setObject(2, companyId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getBoolean(1);
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Could not read cancelled flag for invoice " + invoiceNumber, e);
        }
        throw new IllegalStateException("Invoice not found when reading cancelled flag: " + invoiceNumber);
    }

    private static boolean loadInterestFlag(Integer invoiceNumber) {
        Integer companyId = SSDB.getInstance().getCurrentCompany().getId();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT interest_invoiced FROM tbl_invoice WHERE number=? AND companyid=?")) {
            statement.setObject(1, invoiceNumber);
            statement.setObject(2, companyId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getBoolean(1);
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Could not read interest flag for invoice " + invoiceNumber, e);
        }
        throw new IllegalStateException("Invoice not found when reading interest flag: " + invoiceNumber);
    }

    private static int countInvoiceRows(Integer invoiceNumber) {
        Integer companyId = SSDB.getInstance().getCurrentCompany().getId();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT COUNT(*) FROM tbl_invoice_row r " +
                        "JOIN tbl_invoice i ON i.id = r.invoice_id " +
                        "WHERE i.number=? AND i.companyid=?")) {
            statement.setObject(1, invoiceNumber);
            statement.setObject(2, companyId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getInt(1);
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Could not count invoice rows for invoice " + invoiceNumber, e);
        }
        return 0;
    }

    private static int countInvoiceRecords(Integer invoiceNumber) {
        Integer companyId = SSDB.getInstance().getCurrentCompany().getId();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT COUNT(*) FROM tbl_invoice WHERE number=? AND companyid=?")) {
            statement.setObject(1, invoiceNumber);
            statement.setObject(2, companyId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getInt(1);
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Could not count invoice records for invoice " + invoiceNumber, e);
        }
        return 0;
    }
}
