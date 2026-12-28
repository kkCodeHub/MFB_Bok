package se.swedsoft.bookkeeping.gui.voucher;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import se.swedsoft.bookkeeping.data.SSAccount;
import se.swedsoft.bookkeeping.data.SSNewAccountingYear;
import se.swedsoft.bookkeeping.data.SSNewCompany;
import se.swedsoft.bookkeeping.data.SSVoucher;
import se.swedsoft.bookkeeping.data.SSVoucherRow;
import se.swedsoft.bookkeeping.data.system.SSCompanyYearContext;
import se.swedsoft.bookkeeping.data.system.SSDB;
import se.swedsoft.bookkeeping.data.system.SSSystemConfigContext;
import se.swedsoft.bookkeeping.gui.voucher.panel.SSVoucherPanel;
import se.swedsoft.bookkeeping.persistence.Repositories;

import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JFormattedTextField;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests changing the description and date of a registered voucher, and showing such a voucher.
 */
@Tag("integration")
class SSVoucherDescriptionAndDateTest {

    private static final String JDBC_URL = "jdbc:hsqldb:mem:fribok_test_voucher_description_date";

    private static final LocalDate VOUCHER_DATE = LocalDate.of(2025, 2, 1);

    private static final LocalDate NEW_DATE = LocalDate.of(2025, 3, 15);

    private static final LocalDateTime REGISTERED = LocalDateTime.of(2025, 2, 2, 10, 30);

    private static final String SERIES = "Q";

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
        company.setName("Voucher Description And Date Test AB");
        SSCompanyYearContext.addCompany(company);
        SSDB.getInstance().setCurrentCompany(company);

        year = new SSNewAccountingYear();
        year.setLocalFrom(LocalDate.of(2025, 1, 1));
        year.setLocalTo(LocalDate.of(2025, 12, 31));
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
        voucher.setRDate(REGISTERED);
        voucher.setDescription("Cash sale");
        voucher.addVoucherRow(new SSAccount(1910), new BigDecimal("100.00"), null);
        voucher.addVoucherRow(new SSAccount(3010), null, new BigDecimal("100.00"));
        Repositories.vouchers().addWithAutoNumber(voucher);
        original = stored(voucher.getNumber());
    }

    @Test
    void editingShowsVoucherWithOnlyDescriptionAndDateUnlocked() throws Exception {
        LocalDate before = LocalDate.now();
        SSVoucherPanel panel = createEditingPanel();
        LocalDate after = LocalDate.now();

        assertThat(getField(panel, "iNumber", JFormattedTextField.class).getValue()).isEqualTo(original.getNumber());
        assertThat(panel.getVoucher().getSeries()).isEqualTo(SERIES);
        assertThat(panel.getVoucher().getLocalDate()).isEqualTo(VOUCHER_DATE);
        assertThat(descriptionField(panel).getText()).isEqualTo("Cash sale");
        assertThat(getField(panel, "iRegistrationDate", JTextField.class).getText())
                .isIn(before.toString(), after.toString());
        assertThat(descriptionField(panel).isEditable()).isTrue();
        assertThat(panel.getDate().isEnabled()).isTrue();
        assertRowsAreLocked(panel);
        assertThat(okButton(panel).isEnabled()).isFalse();
    }

    @Test
    void okButtonStaysEnabledWhenDescriptionIsChangedBack() throws Exception {
        SSVoucherPanel panel = createEditingPanel();

        SwingUtilities.invokeAndWait(() -> descriptionField(panel).setText("Changed"));
        assertThat(okButton(panel).isEnabled()).isTrue();
        assertThat(panel.getVoucher().hasSameDescriptionAndDate(original)).isFalse();

        SwingUtilities.invokeAndWait(() -> descriptionField(panel).setText("Cash sale"));
        assertThat(okButton(panel).isEnabled()).isTrue();
        assertThat(panel.getVoucher().hasSameDescriptionAndDate(original)).isTrue();
    }

    @Test
    void emptyDescriptionDisablesOkButton() throws Exception {
        SSVoucherPanel panel = createEditingPanel();

        SwingUtilities.invokeAndWait(() -> descriptionField(panel).setText(""));

        assertThat(okButton(panel).isEnabled()).isFalse();
    }

    @Test
    void okButtonIsEnabledWhenDateIsSelected() throws Exception {
        SSVoucherPanel panel = createEditingPanel();

        SwingUtilities.invokeAndWait(() -> panel.getDate().setLocalDate(NEW_DATE));

        assertThat(okButton(panel).isEnabled()).isTrue();
        assertThat(panel.getVoucher().getLocalDate()).isEqualTo(NEW_DATE);
    }

    @Test
    void typedDateEnablesOkButtonAndIsStoredOnCommit() throws Exception {
        SSVoucherPanel panel = createEditingPanel();
        JTextField field = ((JSpinner.DateEditor) panel.getDate().getEditor()).getTextField();

        SwingUtilities.invokeAndWait(() -> {
            field.setText(NEW_DATE.toString());
            KeyEvent typed = new KeyEvent(field, KeyEvent.KEY_RELEASED, 0, 0, KeyEvent.VK_5, '5');
            for (KeyListener listener : field.getKeyListeners()) {
                listener.keyReleased(typed);
            }
        });
        assertThat(okButton(panel).isEnabled()).isTrue();

        SwingUtilities.invokeAndWait(panel::commitDate);
        assertThat(panel.getVoucher().getLocalDate()).isEqualTo(NEW_DATE);
    }

    @Test
    void changeIsSavedInEditedColumnsAndOriginalValuesAreKept() throws Exception {
        SSVoucherPanel panel = createEditingPanel();
        SwingUtilities.invokeAndWait(() -> descriptionField(panel).setText("Changed"));

        LocalDateTime before = LocalDateTime.now().minusSeconds(1);
        SSVoucherDialog.saveDescriptionAndDate(stored(original.getNumber()), panel.getVoucher());
        LocalDateTime after = LocalDateTime.now().plusSeconds(1);

        SSVoucher saved = stored(original.getNumber());
        String user = System.getProperty("user.name");
        assertThat(saved.isEdited()).isTrue();
        assertThat(saved.getEditedDescription()).isEqualTo("Changed");
        assertThat(saved.getEditedLocalDate()).isEqualTo(VOUCHER_DATE);
        assertThat(saved.getEditedRDate()).isBetween(before, after);
        assertThat(saved.getEditedSignature()).isEqualTo(user.substring(0, Math.min(user.length(), 20)));
        assertThat(saved.getDescription()).isEqualTo("Cash sale");
        assertThat(saved.getLocalDate()).isEqualTo(VOUCHER_DATE);
        assertThat(saved.getRDate()).isEqualTo(REGISTERED);
        assertThat(saved.getRows()).extracting(SSVoucherRow::getAccountNr).containsExactly(1910, 3010);
        assertThat(saved.getCorrectedBy()).isNull();
    }

    @Test
    void longLoginNameIsShortened() {
        String user = System.getProperty("user.name");
        try {
            System.setProperty("user.name", "u".repeat(30));
            SSVoucherDialog.saveDescriptionAndDate(original, new SSVoucher(original));
        } finally {
            System.setProperty("user.name", user);
        }

        assertThat(stored(original.getNumber()).getEditedSignature()).isEqualTo("u".repeat(20));
    }

    @Test
    void editedVoucherIsShownWithEditedValuesAndEverythingLocked() throws Exception {
        SSVoucher changed = new SSVoucher(original);
        changed.setDescription("Changed");
        changed.setLocalDate(NEW_DATE);
        SSVoucherDialog.saveDescriptionAndDate(original, changed);
        SSVoucher edited = stored(original.getNumber());

        SSVoucherPanel[] holder = new SSVoucherPanel[1];
        SwingUtilities.invokeAndWait(() -> {
            holder[0] = new SSVoucherPanel(null);
            holder[0].setReadOnlyVoucher(edited);
        });
        SSVoucherPanel panel = holder[0];

        assertThat(descriptionField(panel).getText()).isEqualTo("Changed");
        assertThat(panel.getDate().getLocalDate()).isEqualTo(NEW_DATE);
        assertThat(getField(panel, "iRegistrationDate", JTextField.class).getText())
                .isEqualTo(edited.getEditedRDate().toLocalDate().toString());
        assertThat(descriptionField(panel).isEditable()).isFalse();
        assertThat(descriptionField(panel).isFocusable()).isFalse();
        assertThat(panel.getDate().isEnabled()).isFalse();
        assertRowsAreLocked(panel);
        assertThat(okButton(panel).isEnabled()).isFalse();
        assertThat(getField(panel, "iCancelButton", JComponent.class).isEnabled()).isTrue();
    }

    private static void assertRowsAreLocked(SSVoucherPanel panel) throws Exception {
        JTable table = getField(panel, "iTable", JTable.class);
        assertThat(table.getRowCount()).isEqualTo(2);
        for (int row = 0; row < table.getRowCount(); row++) {
            for (int column = 0; column < table.getColumnCount(); column++) {
                assertThat(table.isCellEditable(row, column)).as("row %d column %d", row, column).isFalse();
            }
        }

        SwingUtilities.invokeAndWait(() -> table.setRowSelectionInterval(0, 0));
        for (String name : new String[] {"iSeries", "iStoreAsTemplate", "iAddAccountButton", "iDeleteRowButton",
                "iMarkRowButton", "iReopenDialog"}) {
            assertThat(getField(panel, name, JComponent.class).isEnabled()).as(name).isFalse();
        }
        assertThat(getField(panel, "iReopenDialog", JCheckBox.class).isSelected()).isFalse();
    }

    private SSVoucherPanel createEditingPanel() throws Exception {
        SSVoucherPanel[] holder = new SSVoucherPanel[1];
        SwingUtilities.invokeAndWait(() -> {
            holder[0] = new SSVoucherPanel(null);
            holder[0].setDescriptionAndDateEditing(original);
        });
        return holder[0];
    }

    private static JTextField descriptionField(SSVoucherPanel panel) {
        try {
            return (JTextField) getField(panel, "iDescription", JComponent.class).getComponent(0);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static JComponent okButton(SSVoucherPanel panel) throws ReflectiveOperationException {
        return getField(panel, "iOkButton", JComponent.class);
    }

    private static SSVoucher stored(int number) {
        return Repositories.vouchers().findBySeriesAndNumber(year, SERIES, number).orElseThrow();
    }

    private static <T> T getField(Object target, String fieldName, Class<T> type) throws ReflectiveOperationException {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        return type.cast(field.get(target));
    }
}
