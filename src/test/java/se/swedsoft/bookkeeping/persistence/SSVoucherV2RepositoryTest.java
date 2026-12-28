package se.swedsoft.bookkeeping.persistence;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import se.swedsoft.bookkeeping.data.SSNewAccountingYear;
import se.swedsoft.bookkeeping.data.SSNewCompany;
import se.swedsoft.bookkeeping.data.SSVoucher;
import se.swedsoft.bookkeeping.data.SSVoucherRow;
import se.swedsoft.bookkeeping.data.system.SSDB;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("integration")
class SSVoucherV2RepositoryTest {

    private static final String JDBC_URL = "jdbc:hsqldb:mem:fribok_test_v2_voucher_repo";

    private static Connection connection;
    private static SSNewAccountingYear year;

    @BeforeAll
    static void setupV2Schema() throws Exception {
        System.setProperty("fribok.schema.version", "v2");

        Class.forName("org.hsqldb.jdbcDriver");
        connection = DriverManager.getConnection(JDBC_URL, "sa", "");

        se.swedsoft.bookkeeping.data.system.SSSystemConfigContext.startupLocal(connection);

        Integer companyId = createCompany("V2 Voucher Repo Test AB");
        SSNewCompany company = new SSNewCompany();
        company.setId(companyId);
        company.setName("V2 Voucher Repo Test AB");
        SSDB.getInstance().setCurrentCompany(company);

        year = new SSNewAccountingYear();
        year.setLocalFrom(LocalDate.of(2026, 1, 1));
        year.setLocalTo(LocalDate.of(2026, 12, 31));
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
        SSDB.getInstance().setCurrentYear(year);
    }

    @Test
    void addUpdateDeleteVoucherViaRepository() {
        SSVoucher voucher = new SSVoucher(61001);
        voucher.setSeries("B");
        voucher.setLocalDate(LocalDate.of(2026, 6, 15));
        voucher.setDescription("Voucher repository test");
        voucher.getRows().add(voucherRow(1910, new BigDecimal("500.00"), null));
        voucher.getRows().add(voucherRow(3010, null, new BigDecimal("500.00")));

        Repositories.vouchers().add(voucher);

        Optional<SSVoucher> fetched = Repositories.vouchers().findByNumber(year, 61001);
        assertThat(fetched).isPresent();
        assertThat(fetched.get().getSeries()).isEqualTo("B");
        assertThat(fetched.get().getDescription()).isEqualTo("Voucher repository test");
        assertThat(fetched.get().getRows()).hasSize(2);

        SSVoucher updated = fetched.get();
        updated.setDescription("Voucher repository updated");
        Repositories.vouchers().update(updated);

        Optional<SSVoucher> reloaded = Repositories.vouchers().findByNumber(year, 61001);
        assertThat(reloaded).isPresent();
        assertThat(reloaded.get().getDescription()).isEqualTo("Voucher repository updated");

        List<SSVoucher> byYear = Repositories.vouchers().findByYear(year);
        assertThat(byYear).extracting(SSVoucher::getNumber).contains(61001);

        Repositories.vouchers().delete(reloaded.get());
        assertThat(Repositories.vouchers().findByNumber(year, 61001)).isEmpty();
    }

    @Test
    void resolveUpdateAndDeleteBySeriesWhenNumbersOverlap() {
        SSVoucher voucherA = new SSVoucher(61002);
        voucherA.setSeries("A");
        voucherA.setLocalDate(LocalDate.of(2026, 6, 20));
        voucherA.setDescription("Series A voucher");
        voucherA.getRows().add(voucherRow(1910, new BigDecimal("100.00"), null));
        voucherA.getRows().add(voucherRow(3010, null, new BigDecimal("100.00")));

        SSVoucher voucherB = new SSVoucher(61002);
        voucherB.setSeries("B");
        voucherB.setLocalDate(LocalDate.of(2026, 6, 21));
        voucherB.setDescription("Series B voucher");
        voucherB.getRows().add(voucherRow(1910, new BigDecimal("200.00"), null));
        voucherB.getRows().add(voucherRow(3010, null, new BigDecimal("200.00")));

        Repositories.vouchers().add(voucherA);
        Repositories.vouchers().add(voucherB);

        Optional<SSVoucher> fetchedA = Repositories.vouchers().findBySeriesAndNumber(year, "A", 61002);
        Optional<SSVoucher> fetchedB = Repositories.vouchers().findBySeriesAndNumber(year, "B", 61002);
        assertThat(fetchedA).isPresent();
        assertThat(fetchedB).isPresent();
        assertThat(fetchedA.get().getDescription()).isEqualTo("Series A voucher");
        assertThat(fetchedB.get().getDescription()).isEqualTo("Series B voucher");

        SSVoucher updatedB = fetchedB.get();
        updatedB.setDescription("Series B voucher updated");
        Repositories.vouchers().update(updatedB);

        Optional<SSVoucher> reloadedA = Repositories.vouchers().findBySeriesAndNumber(year, "A", 61002);
        Optional<SSVoucher> reloadedB = Repositories.vouchers().findBySeriesAndNumber(year, "B", 61002);
        assertThat(reloadedA).isPresent();
        assertThat(reloadedB).isPresent();
        assertThat(reloadedA.get().getDescription()).isEqualTo("Series A voucher");
        assertThat(reloadedB.get().getDescription()).isEqualTo("Series B voucher updated");

        Repositories.vouchers().delete(reloadedB.get());
        assertThat(Repositories.vouchers().findBySeriesAndNumber(year, "A", 61002)).isPresent();
        assertThat(Repositories.vouchers().findBySeriesAndNumber(year, "B", 61002)).isEmpty();

        Repositories.vouchers().delete(reloadedA.get());
    }

    @Test
    void rDateIsStoredUpdatedAndCleared() {
        LocalDateTime initial = LocalDateTime.of(2026, 6, 15, 13, 45, 30, 123_456_000);
        LocalDateTime changed = LocalDateTime.of(2026, 7, 1, 8, 5, 0);
        SSVoucher voucher = new SSVoucher(61003);
        voucher.setSeries("C");
        voucher.setLocalDate(LocalDate.of(2026, 6, 15));
        voucher.setDescription("RDATE voucher");
        voucher.setRDate(initial);

        Repositories.vouchers().add(voucher);
        SSVoucher stored = Repositories.vouchers().findBySeriesAndNumber(year, "C", 61003).orElseThrow();
        assertThat(stored.getRDate()).isEqualTo(initial);
        assertThat(new SSVoucher(stored).getRDate()).isEqualTo(initial);

        stored.setRDate(changed);
        Repositories.vouchers().update(stored);
        assertThat(Repositories.vouchers().findByNumber(year, 61003).orElseThrow().getRDate()).isEqualTo(changed);
        assertThat(Repositories.vouchers().findByYear(year))
                .filteredOn(v -> v.getNumber() == 61003)
                .extracting(SSVoucher::getRDate)
                .containsExactly(changed);

        stored.setRDate(null);
        Repositories.vouchers().update(stored);
        SSVoucher cleared = Repositories.vouchers().findBySeriesAndNumber(year, "C", 61003).orElseThrow();
        assertThat(cleared.getRDate()).isNull();
        assertThat(cleared.getDescription()).isEqualTo("RDATE voucher");

        Repositories.vouchers().delete(cleared);
        assertThat(Repositories.vouchers().findBySeriesAndNumber(year, "C", 61003)).isEmpty();
    }

    @Test
    void newVoucherWithoutRDateIsRegisteredWithCurrentTimestamp() {
        SSVoucher voucher = new SSVoucher(61004);
        voucher.setSeries("D");
        voucher.setLocalDate(LocalDate.of(2026, 6, 15));
        voucher.setDescription("Voucher without RDATE");

        LocalDateTime before = LocalDateTime.now().minusSeconds(1);
        Repositories.vouchers().add(voucher);
        LocalDateTime after = LocalDateTime.now().plusSeconds(1);

        SSVoucher stored = Repositories.vouchers().findBySeriesAndNumber(year, "D", 61004).orElseThrow();
        assertThat(stored.getRDate()).isBetween(before, after);
        assertThat(voucher.getRDate()).isBetween(before, after);

        Repositories.vouchers().delete(stored);
    }

    @Test
    void signatureAndEditedFieldsAreStoredUpdatedAndCleared() {
        String maxDescription = "x".repeat(100);
        String maxSignature = "s".repeat(20);
        LocalDateTime editedRDate = LocalDateTime.of(2026, 6, 17, 9, 15, 30);
        SSVoucher voucher = new SSVoucher(61005);
        voucher.setSeries("E");
        voucher.setLocalDate(LocalDate.of(2026, 6, 15));
        voucher.setDescription(maxDescription + " too long");
        voucher.setSignature(maxSignature);

        Repositories.vouchers().add(voucher);
        SSVoucher stored = Repositories.vouchers().findBySeriesAndNumber(year, "E", 61005).orElseThrow();
        assertThat(stored.getDescription()).isEqualTo(maxDescription);
        assertThat(stored.getSignature()).isEqualTo(maxSignature);
        assertNoEditedFields(stored);

        stored.setSignature("AB");
        stored.setEditedDescription(maxDescription);
        stored.setEditedLocalDate(LocalDate.of(2026, 6, 16));
        stored.setEditedRDate(editedRDate);
        stored.setEditedSignature(maxSignature);
        stored.setEdited(true);
        Repositories.vouchers().update(stored);

        SSVoucher byYear = Repositories.vouchers().findByYear(year).stream()
                .filter(v -> v.getNumber() == 61005).findFirst().orElseThrow();
        for (SSVoucher updated : List.of(byYear, Repositories.vouchers().findByNumber(year, 61005).orElseThrow())) {
            assertThat(updated.getSignature()).isEqualTo("AB");
            assertThat(updated.getEditedDescription()).isEqualTo(maxDescription);
            assertThat(updated.getEditedLocalDate()).isEqualTo(LocalDate.of(2026, 6, 16));
            assertThat(updated.getEditedRDate()).isEqualTo(editedRDate);
            assertThat(updated.getEditedSignature()).isEqualTo(maxSignature);
            assertThat(updated.isEdited()).isTrue();
        }

        // Adding a voucher must store the edited fields as well
        Repositories.vouchers().delete(stored);
        Repositories.vouchers().add(stored);
        SSVoucher added = Repositories.vouchers().findBySeriesAndNumber(year, "E", 61005).orElseThrow();
        assertThat(added.getEditedDescription()).isEqualTo(maxDescription);
        assertThat(added.getEditedLocalDate()).isEqualTo(LocalDate.of(2026, 6, 16));
        assertThat(added.getEditedRDate()).isEqualTo(editedRDate);
        assertThat(added.getEditedSignature()).isEqualTo(maxSignature);
        assertThat(added.isEdited()).isTrue();

        added.setSignature(null);
        added.setEditedDescription(null);
        added.setEditedLocalDate(null);
        added.setEditedRDate(null);
        added.setEditedSignature(null);
        added.setEdited(false);
        Repositories.vouchers().update(added);
        SSVoucher cleared = Repositories.vouchers().findBySeriesAndNumber(year, "E", 61005).orElseThrow();
        assertThat(cleared.getSignature()).isNull();
        assertNoEditedFields(cleared);

        Repositories.vouchers().delete(cleared);
    }

    private static void assertNoEditedFields(SSVoucher voucher) {
        assertThat(voucher.getEditedDescription()).isNull();
        assertThat(voucher.getEditedLocalDate()).isNull();
        assertThat(voucher.getEditedRDate()).isNull();
        assertThat(voucher.getEditedSignature()).isNull();
        assertThat(voucher.isEdited()).isFalse();
    }

    private static SSVoucherRow voucherRow(int accountNumber, BigDecimal debet, BigDecimal credit) {
        SSVoucherRow row = new SSVoucherRow();
        row.setAccountNr(accountNumber);
        row.setDebet(debet);
        row.setCredit(credit);
        return row;
    }

    private static Integer createCompany(String name) throws Exception {
        se.swedsoft.bookkeeping.data.SSNewCompany company = new se.swedsoft.bookkeeping.data.SSNewCompany();
        company.setName(name);
        se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.addCompany(company);
        return company.getId();
    }
}
