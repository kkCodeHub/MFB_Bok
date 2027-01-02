package se.swedsoft.bookkeeping.gui.voucher;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import se.swedsoft.bookkeeping.data.SSAccount;
import se.swedsoft.bookkeeping.data.SSAccountPlan;
import se.swedsoft.bookkeeping.data.SSNewAccountingYear;
import se.swedsoft.bookkeeping.data.SSNewCompany;
import se.swedsoft.bookkeeping.data.SSVoucher;
import se.swedsoft.bookkeeping.data.SSVoucherRow;
import se.swedsoft.bookkeeping.data.system.SSCompanyYearContext;
import se.swedsoft.bookkeeping.data.system.SSDB;
import se.swedsoft.bookkeeping.data.system.SSSystemConfigContext;
import se.swedsoft.bookkeeping.gui.voucher.panel.SSVoucherPanel;
import se.swedsoft.bookkeeping.persistence.Repositories;

import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests the correction voucher that is created with reversed amounts.
 */
@Tag("integration")
class SSReversedCorrectionVoucherTest {

    private static final String JDBC_URL = "jdbc:hsqldb:mem:fribok_test_reversed_correction";

    private static final LocalDate VOUCHER_DATE = LocalDate.of(2025, 2, 1);

    private static final String SERIES = "Q";

    private static final int COLUMN_EDITED = 6;

    private static final int COLUMN_SIGNATURE = 7;

    private static Connection connection;

    private static SSNewAccountingYear year;

    private SSVoucher original;

    @BeforeAll
    static void setup() throws Exception {
        System.setProperty("fribok.schema.version", "v2");
        Class.forName("org.hsqldb.jdbcDriver");
        connection = DriverManager.getConnection(JDBC_URL, "sa", "");
        SSSystemConfigContext.startupLocal(connection);

        SSNewCompany company = new SSNewCompany();
        company.setName("Reversed Correction Test AB");
        SSCompanyYearContext.addCompany(company);
        SSDB.getInstance().setCurrentCompany(company);

        SSAccount sales = new SSAccount(3010);
        sales.setProjectRequired(true);
        sales.setResultUnitRequired(true);
        List<SSAccount> accounts = new LinkedList<>();
        accounts.add(new SSAccount(1910));
        accounts.add(sales);
        SSAccountPlan accountPlan = new SSAccountPlan("BAS");
        accountPlan.setAccounts(accounts);

        year = new SSNewAccountingYear();
        year.setLocalFrom(LocalDate.of(2025, 1, 1));
        year.setLocalTo(LocalDate.of(2025, 12, 31));
        year.setAccountPlan(accountPlan);
        SSCompanyYearContext.addAccountingYear(year);
        SSDB.getInstance().setCurrentYear(year);

        Repositories.init(SSDB.getInstance());
    }

    @AfterAll
    static void teardown() throws Exception {
        try {
            connection.close();
        } finally {
            System.clearProperty("fribok.schema.version");
        }
    }

    @BeforeEach
    void saveOriginal() {
        SSVoucher voucher = new SSVoucher(1);
        voucher.setSeries(SERIES);
        voucher.setLocalDate(VOUCHER_DATE);
        voucher.setDescription("Cash sale");
        voucher.addVoucherRow(new SSAccount(1910), new BigDecimal("100.00"), null);
        voucher.addVoucherRow(new SSAccount(3010), null, new BigDecimal("100.00"));
        Repositories.vouchers().addWithAutoNumber(voucher);
        original = stored(voucher.getNumber());
    }

    @Test
    void reversedCorrectionCopiesOriginalWithReversedAndSignedRows() {
        LocalDateTime before = LocalDateTime.now().minusSeconds(1);
        SSVoucher correction = SSVoucherDialog.createCorrectionVoucher(original);

        assertThat(correction.getLocalDate()).isEqualTo(VOUCHER_DATE);
        assertThat(correction.getSeries()).isEqualTo(SERIES);
        assertThat(correction.getCorrects()).isEqualTo(original);
        assertThat(correction.getRows()).extracting(SSVoucherRow::getAccountNr).containsExactly(1910, 3010);
        assertThat(correction.getRows().get(0).getDebet()).isNull();
        assertThat(correction.getRows().get(0).getCredit()).isEqualByComparingTo("100");
        assertThat(correction.getRows().get(1).getDebet()).isEqualByComparingTo("100");
        assertThat(correction.getRows().get(1).getCredit()).isNull();
        assertThat(correction.getRows()).allSatisfy(row -> {
            assertThat(row.getEditedDateTime()).isAfter(before);
            assertThat(row.getEditedSignature()).isEqualTo(System.getProperty("user.name"));
            assertThat(row.isAdded()).isFalse();
        });
    }

    @Test
    void correctionOfEditedVoucherUsesEditedDescriptionAndDate() {
        SSVoucher changed = new SSVoucher(original);
        changed.setDescription("Edited");
        changed.setLocalDate(VOUCHER_DATE.plusMonths(1));
        SSVoucherDialog.saveDescriptionAndDate(original, changed);

        SSVoucher correction = SSVoucherDialog.createCorrectionVoucher(original);
        assertThat(correction.getLocalDate()).isEqualTo(VOUCHER_DATE.plusMonths(1));
        assertThat(correction.getDescription()).contains("(Edited)");
        assertThat(correction.isEdited()).isFalse();

        SSVoucherDialog.saveCorrectionVoucher(original, correction);
        SSVoucher storedOriginal = stored(original.getNumber());
        assertThat(storedOriginal.isEdited()).isTrue();
        assertThat(storedOriginal.getEditedDescription()).isEqualTo("Edited");
        assertThat(storedOriginal.getCorrects()).isEqualTo(storedOriginal);
        assertThat(storedOriginal.getCorrectedBy()).isEqualTo(correction);
        SSVoucher storedCorrection = stored(correction.getNumber());
        assertThat(storedCorrection.getCorrects()).isEqualTo(storedOriginal);
        assertThat(storedCorrection.getCorrectedBy()).isNull();
    }

    @Test
    void correctionGetsPreviousValuesOfEditedVoucher() {
        original.setSignature("AB");
        original.setEditedDescription("Edited");
        original.setEditedLocalDate(VOUCHER_DATE.plusMonths(1));
        original.setEditedRDate(LocalDateTime.of(2025, 2, 2, 8, 0));
        original.setEditedSignature("CD");

        SSVoucher correction = SSVoucherDialog.createCorrectionVoucher(original);

        assertThat(correction.getEditedDescription()).isEqualTo("Cash sale");
        assertThat(correction.getEditedLocalDate()).isEqualTo(VOUCHER_DATE);
        assertThat(correction.getEditedSignature()).isEqualTo("CD");
        assertThat(correction.getEditedRDate()).isNull();
        assertThat(correction.getSignature()).isNull();
        assertThat(correction.isEdited()).isFalse();
    }

    @Test
    void correctionOfUnchangedVoucherHasNoEditedValues() {
        SSVoucher correction = SSVoucherDialog.createCorrectionVoucher(original);

        assertThat(correction.getEditedDescription()).isNull();
        assertThat(correction.getEditedLocalDate()).isNull();
        assertThat(correction.getEditedRDate()).isNull();
        assertThat(correction.getEditedSignature()).isNull();
    }

    @Test
    void savedCorrectionOfEditedVoucherShowsItsOwnAndThePreviousValues() throws Exception {
        SSVoucher edited = new SSVoucher(original);
        edited.setDescription("Edited");
        edited.setLocalDate(VOUCHER_DATE.plusMonths(1));
        SSVoucherDialog.saveDescriptionAndDate(original, edited);
        SSVoucherDialog.saveCorrectionVoucher(original, createPanel().getVoucher());

        SSVoucher saved = stored(original.getNumber() + 1);
        assertThat(saved.getCurrentDescription()).isEqualTo(saved.getDescription()).contains("(Edited)");
        assertThat(saved.getCurrentLocalDate()).isEqualTo(VOUCHER_DATE.plusMonths(1));

        SSVoucherPanel[] holder = new SSVoucherPanel[1];
        SwingUtilities.invokeAndWait(() -> {
            holder[0] = new SSVoucherPanel(null);
            holder[0].setReadOnlyVoucher(saved);
        });
        assertThat(holder[0].getVoucher().getDescription()).isEqualTo(saved.getDescription());
        assertThat(getField(holder[0], "iRegistrationDate", JTextField.class).getText())
                .isEqualTo(saved.getRDate().toLocalDate().toString());
        assertThat(getField(holder[0], "iPreviousDescription", JTextField.class).getText()).isEqualTo("Cash sale");
        assertThat(getField(holder[0], "iPreviousDate", JTextField.class).getText())
                .isEqualTo(VOUCHER_DATE.toString());
        assertThat(getField(holder[0], "iPreviousSignature", JTextField.class).getText())
                .isEqualTo(original.getEditedSignature());
    }

    @Test
    void correctionOfVoucherWithLongDescriptionCanBeSaved() throws Exception {
        original.setDescription("x".repeat(SSVoucher.DESCRIPTION_MAX_LENGTH));
        SSVoucherDialog.saveCorrectionVoucher(original, createPanel().getVoucher());

        assertThat(stored(original.getNumber() + 1).getDescription())
                .hasSize(SSVoucher.DESCRIPTION_MAX_LENGTH)
                .endsWith("xxx");
    }

    @Test
    void onlySignatureCanBeEditedInTable() throws Exception {
        JTable table = getField(createPanel(), "iTable", JTable.class);

        assertThat(table.getColumnCount()).isEqualTo(8);
        assertThat(table.getRowCount()).isEqualTo(2);
        for (int row = 0; row < table.getRowCount(); row++) {
            for (int column = 0; column < table.getColumnCount(); column++) {
                assertThat(table.isCellEditable(row, column))
                        .as("row %d column %d", row, column)
                        .isEqualTo(column == COLUMN_SIGNATURE);
            }
            assertThat(table.getValueAt(row, COLUMN_EDITED)).isNotNull();
            assertThat(table.getValueAt(row, COLUMN_SIGNATURE)).isEqualTo(System.getProperty("user.name"));
        }
    }

    @Test
    void lockedComponentsStayDisabledWhenRowIsSelected() throws Exception {
        SSVoucherPanel panel = createPanel();
        JTable table = getField(panel, "iTable", JTable.class);
        SwingUtilities.invokeAndWait(() -> table.setRowSelectionInterval(0, 0));

        for (String name : new String[] {"iSeries", "iDate", "iDescription", "iStoreAsTemplate",
                "iAddAccountButton", "iDeleteRowButton"}) {
            assertThat(getField(panel, name, JComponent.class).isEnabled()).as(name).isFalse();
        }
        assertThat(getField(panel, "iDescription", JComponent.class).getComponent(0).isFocusable()).isFalse();
        assertThat(getField(panel, "iOkButton", JComponent.class).isEnabled()).isTrue();
    }

    @Test
    void panelShowsSeriesOfOriginalNextNumberAndToday() throws Exception {
        LocalDate before = LocalDate.now();
        SSVoucherPanel panel = createPanel();
        LocalDate after = LocalDate.now();

        assertThat(getField(panel, "iSeries", JComboBox.class).getSelectedItem().toString()).startsWith(SERIES);
        assertThat(panel.getVoucher().getSeries()).isEqualTo(SERIES);
        assertThat(panel.getVoucher().getNumber()).isEqualTo(original.getNumber() + 1);
        assertThat(panel.getVoucher().getLocalDate()).isEqualTo(VOUCHER_DATE);
        assertThat(getField(panel, "iRegistrationDate", JTextField.class).getText())
                .isIn(before.toString(), after.toString());
    }

    @Test
    void panelShowsPreviousValuesOfOriginalOnlyWhenItIsChanged() throws Exception {
        SSVoucherPanel unchanged = createPanel();
        assertThat(getField(unchanged, "iPreviousPanel", JComponent.class).isVisible()).isTrue();
        assertThat(getField(unchanged, "iPreviousDescription", JTextField.class).getText()).isEmpty();
        assertThat(getField(unchanged, "iPreviousDate", JTextField.class).getText()).isEmpty();
        assertThat(getField(unchanged, "iPreviousSignature", JTextField.class).getText()).isEmpty();
        for (String name : new String[] {"iStoreAsTemplate", "iDeleteRowButton", "iMarkRowButton"}) {
            assertThat(getField(unchanged, name, JComponent.class).isVisible()).as(name).isFalse();
        }

        SSVoucher edited = new SSVoucher(original);
        edited.setDescription("Edited");
        edited.setLocalDate(VOUCHER_DATE.plusMonths(1));
        SSVoucherDialog.saveDescriptionAndDate(original, edited);

        SSVoucherPanel changed = createPanel();
        assertThat(getField(changed, "iPreviousDescription", JTextField.class).getText()).isEqualTo("Cash sale");
        assertThat(getField(changed, "iPreviousDate", JTextField.class).getText()).isEqualTo(VOUCHER_DATE.toString());
        assertThat(getField(changed, "iPreviousSignature", JTextField.class).getText())
                .isEqualTo(original.getEditedSignature());
    }

    @Test
    void missingSignatureOnAnyRowPreventsRegistration() throws Exception {
        SSVoucherPanel panel = createPanel();
        JTable table = getField(panel, "iTable", JTable.class);
        JComponent okButton = getField(panel, "iOkButton", JComponent.class);

        SwingUtilities.invokeAndWait(() -> table.setValueAt(" ", 1, COLUMN_SIGNATURE));
        assertThat(panel.isValid()).isFalse();
        assertThat(okButton.isEnabled()).isFalse();

        SwingUtilities.invokeAndWait(() -> table.setValueAt("Anna", 1, COLUMN_SIGNATURE));
        assertThat(panel.isValid()).isTrue();
        assertThat(okButton.isEnabled()).isTrue();
    }

    @Test
    void savedCorrectionKeepsDateAndSharesTimestampWithRows() throws Exception {
        SSVoucher correction = createPanel().getVoucher();
        SSVoucherDialog.saveCorrectionVoucher(original, correction);

        SSVoucher storedCorrection = stored(original.getNumber() + 1);
        assertThat(storedCorrection.getLocalDate()).isEqualTo(VOUCHER_DATE);
        assertThat(storedCorrection.getCorrects()).isEqualTo(original);
        assertThat(storedCorrection.getRDate()).isNotNull();
        assertThat(storedCorrection.getRows()).hasSize(2).allSatisfy(row -> {
            assertThat(row.getEditedDateTime()).isEqualTo(storedCorrection.getRDate());
            assertThat(row.getEditedSignature()).isEqualTo(System.getProperty("user.name"));
        });
        assertThat(stored(original.getNumber()).getCorrectedBy()).isEqualTo(storedCorrection);
    }

    @Test
    void savedCorrectionMarksBothVouchersAsEdited() throws Exception {
        SSVoucherDialog.saveCorrectionVoucher(original, createPanel().getVoucher());

        for (int number : new int[] {original.getNumber(), original.getNumber() + 1}) {
            SSVoucher saved = stored(number);
            assertThat(saved.isEdited()).as("voucher %d", number).isTrue();
            assertThat(saved.hasEditedDescriptionAndDate()).as("voucher %d", number).isFalse();
            assertThat(saved.getCurrentDescription()).isEqualTo(saved.getDescription());
            assertThat(saved.getCurrentLocalDate()).isEqualTo(VOUCHER_DATE);
        }
    }

    private SSVoucherPanel createPanel() throws Exception {
        SSVoucher correction = SSVoucherDialog.createCorrectionVoucher(original);
        SSVoucherPanel[] holder = new SSVoucherPanel[1];
        SwingUtilities.invokeAndWait(() -> {
            holder[0] = new SSVoucherPanel(null);
            holder[0].setReversedCorrection(correction);
        });
        return holder[0];
    }

    private static SSVoucher stored(int number) {
        return Repositories.vouchers().findBySeriesAndNumber(year, SERIES, number).orElseThrow();
    }

    private static <T> T getField(Object target, String fieldName, Class<T> type) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        return type.cast(field.get(target));
    }
}
