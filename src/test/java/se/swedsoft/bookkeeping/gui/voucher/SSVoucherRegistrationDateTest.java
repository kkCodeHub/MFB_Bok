package se.swedsoft.bookkeeping.gui.voucher;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import se.swedsoft.bookkeeping.data.SSNewAccountingYear;
import se.swedsoft.bookkeeping.data.SSNewCompany;
import se.swedsoft.bookkeeping.data.SSVoucher;
import se.swedsoft.bookkeeping.data.system.SSCompanyYearContext;
import se.swedsoft.bookkeeping.data.system.SSDB;
import se.swedsoft.bookkeeping.data.system.SSSystemConfigContext;
import se.swedsoft.bookkeeping.gui.voucher.panel.SSVoucherPanel;
import se.swedsoft.bookkeeping.persistence.Repositories;

import javax.swing.JComponent;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.lang.reflect.Field;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("integration")
class SSVoucherRegistrationDateTest {

    private static final String JDBC_URL = "jdbc:hsqldb:mem:fribok_test_voucher_registration_date";

    private static final LocalDateTime REGISTERED = LocalDateTime.of(2025, 3, 4, 23, 59, 58);

    private static Connection connection;

    private static SSNewAccountingYear year;

    @BeforeAll
    static void setup() throws Exception {
        System.setProperty("fribok.schema.version", "v2");
        Class.forName("org.hsqldb.jdbcDriver");
        connection = DriverManager.getConnection(JDBC_URL, "sa", "");
        SSSystemConfigContext.startupLocal(connection);

        SSNewCompany company = new SSNewCompany();
        company.setName("Voucher Registration Date Test AB");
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

    @Test
    void newVoucherShowsTodayInReadOnlyField() throws Exception {
        LocalDate before = LocalDate.now();
        SSVoucherPanel panel = createPanel(voucher(REGISTERED), false);
        LocalDate after = LocalDate.now();

        JTextField field = getField(panel, "iRegistrationDate", JTextField.class);
        JTextField number = getField(panel, "iNumber", JTextField.class);
        assertThat(field.getText()).isIn(before.toString(), after.toString());
        assertThat(field.isEditable()).isFalse();
        assertThat(field.isFocusable()).isFalse();
        assertThat(field.getBackground()).isEqualTo(number.getBackground());
    }

    @Test
    void editedVoucherShowsStoredDate() throws Exception {
        SSVoucherPanel panel = createPanel(voucher(REGISTERED), true);

        assertThat(getField(panel, "iRegistrationDate", JTextField.class).getText()).isEqualTo("2025-03-04");
        assertThat(panel.getVoucher().getRDate()).isEqualTo(REGISTERED);
    }

    @Test
    void editedVoucherWithoutStoredDateShowsEmptyField() throws Exception {
        SSVoucherPanel panel = createPanel(voucher(null), true);

        assertThat(getField(panel, "iRegistrationDate", JTextField.class).getText()).isEmpty();
    }

    @Test
    void registrationDateIsPlacedAboveDate() throws Exception {
        SSVoucherPanel panel = createPanel(voucher(REGISTERED), false);
        SwingUtilities.invokeAndWait(() -> {
            panel.getPanel().setSize(800, 560);
            layoutTree(panel.getPanel());
        });

        JComponent registration = getField(panel, "iRegistrationDate", JComponent.class);
        JComponent series = getField(panel, "iSeries", JComponent.class);
        JComponent number = getField(panel, "iNumber", JComponent.class);
        JComponent date = panel.getDate();
        assertThat(centerY(registration)).isCloseTo(centerY(series), org.assertj.core.api.Assertions.within(2));
        assertThat(centerY(date)).isCloseTo(centerY(number), org.assertj.core.api.Assertions.within(2));
        assertThat(date.getY()).isGreaterThanOrEqualTo(registration.getY() + registration.getHeight());
        assertThat(registration.getX()).isEqualTo(date.getX());
        assertThat(registration.getWidth()).isEqualTo(date.getWidth());
    }

    @Test
    void correctionVoucherGetsOwnTimestampAndMarksOriginal() {
        SSVoucher original = voucher(REGISTERED);
        Repositories.vouchers().addWithAutoNumber(original);
        SSVoucher correction = new SSVoucher(original);
        correction.setCorrects(original);

        LocalDateTime before = LocalDateTime.now().minusSeconds(1);
        SSVoucherDialog.saveCorrectionVoucher(original, correction);

        SSVoucher storedOriginal = Repositories.vouchers()
                .findBySeriesAndNumber(year, "A", original.getNumber()).orElseThrow();
        SSVoucher storedCorrection = Repositories.vouchers()
                .findBySeriesAndNumber(year, "A", correction.getNumber()).orElseThrow();
        assertThat(correction.getNumber()).isNotEqualTo(original.getNumber());
        assertThat(storedOriginal.getCorrectedBy()).isEqualTo(correction);
        assertThat(storedOriginal.getRDate()).isEqualTo(REGISTERED);
        assertThat(storedCorrection.getCorrects()).isEqualTo(original);
        assertThat(storedCorrection.getRDate()).isAfter(before);
    }

    private static SSVoucher voucher(LocalDateTime registered) {
        SSVoucher voucher = new SSVoucher(1);
        voucher.setLocalDate(LocalDate.of(2025, 2, 1));
        voucher.setDescription("Registration date");
        voucher.setRDate(registered);
        return voucher;
    }

    private static SSVoucherPanel createPanel(SSVoucher voucher, boolean editing) throws Exception {
        SSVoucherPanel[] holder = new SSVoucherPanel[1];
        SwingUtilities.invokeAndWait(() -> {
            holder[0] = new SSVoucherPanel(null);
            holder[0].setVoucher(voucher, editing, false);
        });
        return holder[0];
    }

    private static void layoutTree(Container container) {
        container.doLayout();
        for (Component child : container.getComponents()) {
            if (child instanceof Container) {
                layoutTree((Container) child);
            }
        }
    }

    private static int centerY(Component component) {
        return component.getY() + component.getHeight() / 2;
    }

    private static <T> T getField(Object target, String fieldName, Class<T> type) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        return type.cast(field.get(target));
    }
}
