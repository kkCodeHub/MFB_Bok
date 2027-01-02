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
        assertRegistrationControlsAreVisible(panel);
    }

    @Test
    void newVoucherHasClearedAndEnabledTemplateChoice() throws Exception {
        SSVoucherPanel[] holder = new SSVoucherPanel[1];
        SwingUtilities.invokeAndWait(() -> {
            holder[0] = new SSVoucherPanel(null);
            holder[0].setNewVoucher();
        });
        JCheckBox storeAsTemplate = getField(holder[0], "iStoreAsTemplate", JCheckBox.class);
        assertRegistrationControlsAreVisible(holder[0]);

        SwingUtilities.invokeAndWait(() -> {
            // As when a template has been used for the voucher that was registered
            storeAsTemplate.setSelected(true);
            storeAsTemplate.setEnabled(false);
            holder[0].setNewVoucher();
        });
        assertThat(storeAsTemplate.isSelected()).isFalse();
        assertThat(storeAsTemplate.isEnabled()).isTrue();
    }

    @Test
    void unchangedVoucherIsShownLikeNewVoucherWithEverythingLocked() throws Exception {
        SSVoucherPanel[] holder = new SSVoucherPanel[2];
        SwingUtilities.invokeAndWait(() -> {
            holder[0] = new SSVoucherPanel(null);
            holder[0].setReadOnlyVoucher(original);
            holder[1] = new SSVoucherPanel(null);
            holder[1].setNewVoucher();
        });
        SSVoucherPanel panel = holder[0];

        assertRegistrationControlsAreVisible(panel);
        assertThat(getField(panel, "iTable", JTable.class).getColumnCount())
                .isEqualTo(getField(holder[1], "iTable", JTable.class).getColumnCount());
        assertThat(getField(panel, "iNumber", JFormattedTextField.class).getValue()).isEqualTo(original.getNumber());
        assertThat(descriptionField(panel).getText()).isEqualTo("Cash sale");
        assertThat(panel.getDate().getLocalDate()).isEqualTo(VOUCHER_DATE);
        assertThat(getField(panel, "iRegistrationDate", JTextField.class).getText())
                .isEqualTo(REGISTERED.toLocalDate().toString());
        assertThat(descriptionField(panel).isEditable()).isFalse();
        assertThat(descriptionField(panel).isFocusable()).isFalse();
        assertThat(panel.getDate().isEnabled()).isFalse();
        assertRowsAreLocked(panel);
        assertThat(okButton(panel).isEnabled()).isFalse();
        assertThat(getField(panel, "iCancelButton", JComponent.class).isEnabled()).isTrue();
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
        int voucherCount = Repositories.vouchers().findByYear(year).size();

        LocalDateTime before = LocalDateTime.now().minusSeconds(1);
        SSVoucherDialog.saveDescriptionAndDate(stored(original.getNumber()), panel.getVoucher());
        LocalDateTime after = LocalDateTime.now().plusSeconds(1);

        SSVoucher saved = stored(original.getNumber());
        String user = System.getProperty("user.name");
        assertThat(saved.isEdited()).isFalse();
        assertThat(saved.getEditedDescription()).isEqualTo("Changed");
        assertThat(saved.getEditedLocalDate()).isEqualTo(VOUCHER_DATE);
        assertThat(saved.getEditedRDate()).isBetween(before, after);
        assertThat(saved.getEditedSignature()).isEqualTo(user.substring(0, Math.min(user.length(), 20)));
        assertThat(saved.getDescription()).isEqualTo("Cash sale");
        assertThat(saved.getLocalDate()).isEqualTo(VOUCHER_DATE);
        assertThat(saved.getRDate()).isEqualTo(REGISTERED);
        assertThat(saved.getRows()).extracting(SSVoucherRow::getAccountNr).containsExactly(1910, 3010);
        assertThat(saved.getCorrects()).isEqualTo(saved);
        assertThat(saved.getCorrectedBy()).isEqualTo(saved);
        assertThat(saved.isCorrectedByItself()).isTrue();
        assertThat(Repositories.vouchers().findByYear(year)).hasSize(voucherCount);
    }

    @Test
    void changedVoucherCanBeDeleted() {
        SSVoucherDialog.saveDescriptionAndDate(original, new SSVoucher(original));

        Repositories.vouchers().delete(stored(original.getNumber()));

        assertThat(Repositories.vouchers().findBySeriesAndNumber(year, SERIES, original.getNumber())).isEmpty();
    }

    @Test
    void editingStartsFromDescriptionAndDateThatApplyNow() throws Exception {
        original.setEditedDescription("Changed");
        original.setEditedLocalDate(NEW_DATE);

        SSVoucherPanel panel = createEditingPanel();
        assertThat(descriptionField(panel).getText()).isEqualTo("Changed");
        assertThat(panel.getDate().getLocalDate()).isEqualTo(NEW_DATE);
        assertThat(okButton(panel).isEnabled()).isFalse();

        SwingUtilities.invokeAndWait(() -> descriptionField(panel).setText("Changed again"));
        assertThat(okButton(panel).isEnabled()).isTrue();
        assertThat(panel.getVoucher().hasSameDescriptionAndDate(original)).isFalse();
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
        assertPreviousValues(panel, "Cash sale", VOUCHER_DATE.toString(), edited.getEditedSignature());
    }

    private static void assertRegistrationControlsAreVisible(SSVoucherPanel panel) throws Exception {
        assertThat(getField(panel, "iStoreAsTemplate", JComponent.class).isVisible()).isTrue();
        assertThat(getField(panel, "iDeleteRowButton", JComponent.class).isVisible()).isTrue();
        assertThat(getField(panel, "iMarkRowButton", JComponent.class).isVisible()).isFalse();
        assertThat(getField(panel, "iPreviousPanel", JComponent.class).isVisible()).isFalse();
    }

    private static void assertPreviousValues(SSVoucherPanel panel, String description, String date, String signature)
            throws Exception {
        assertThat(getField(panel, "iPreviousPanel", JComponent.class).isVisible()).isTrue();
        assertThat(getField(panel, "iPreviousDescription", JTextField.class).getText()).isEqualTo(description);
        assertThat(getField(panel, "iPreviousDate", JTextField.class).getText()).isEqualTo(date);
        assertThat(getField(panel, "iPreviousSignature", JTextField.class).getText()).isEqualTo(signature);
        for (String name : new String[] {"iStoreAsTemplate", "iDeleteRowButton", "iMarkRowButton"}) {
            assertThat(getField(panel, name, JComponent.class).isVisible()).as(name).isFalse();
        }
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
