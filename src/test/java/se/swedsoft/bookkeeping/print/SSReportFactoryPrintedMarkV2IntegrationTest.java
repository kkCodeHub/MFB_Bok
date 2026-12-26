package se.swedsoft.bookkeeping.print;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import se.swedsoft.bookkeeping.data.SSCreditInvoice;
import se.swedsoft.bookkeeping.data.SSInvoice;
import se.swedsoft.bookkeeping.data.system.SSDB;
import se.swedsoft.bookkeeping.data.system.SSSalesContext;
import se.swedsoft.bookkeeping.persistence.Repositories;
import se.swedsoft.bookkeeping.testsupport.system.SSV2DatabaseFixture;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies that marking a document as printed keeps changes saved while the preview was open.
 */
@Tag("integration")
class SSReportFactoryPrintedMarkV2IntegrationTest {

    private static final String COMPANY = "V2 Printed Mark Test AB";

    private static Connection cConnection;

    @BeforeAll
    static void openDatabase() throws Exception {
        cConnection = SSV2DatabaseFixture.openDatabase("jdbc:hsqldb:mem:fribok_test_v2_printed_mark");
        SSV2DatabaseFixture.setCurrentCompany(SSV2DatabaseFixture.createCompany(cConnection, COMPANY), COMPANY);
        SSV2DatabaseFixture.createAndSetCurrentYear(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));
        Repositories.init(SSDB.getInstance());
    }

    @AfterAll
    static void closeDatabase() throws Exception {
        SSV2DatabaseFixture.clearState();
        SSV2DatabaseFixture.closeDatabase(cConnection);
    }

    @Test
    void markingInvoiceKeepsChangesSavedDuringPreview() {
        SSInvoice iPreviewed = addInvoice();
        SSInvoice iChanged = SSSalesContext.getInvoice(iPreviewed).orElseThrow();

        iChanged.setText("Changed");
        SSSalesContext.updateInvoice(iChanged);
        SSReportFactory.markInvoicesAsPrinted(List.of(iPreviewed));

        assertThat(SSSalesContext.getInvoice(iPreviewed).orElseThrow())
            .matches(SSInvoice::isPrinted, "printed")
            .extracting(SSInvoice::getText).isEqualTo("Changed");
    }

    @Test
    void markingCreditInvoiceKeepsChangesSavedDuringPreview() {
        SSCreditInvoice iPreviewed = new SSCreditInvoice(addInvoice());

        SSSalesContext.addCreditInvoice(iPreviewed);
        SSCreditInvoice iChanged = SSSalesContext.getCreditInvoice(iPreviewed).orElseThrow();

        iChanged.setText("Changed");
        SSSalesContext.updateCreditInvoice(iChanged);
        SSReportFactory.markCreditInvoicesAsPrinted(List.of(iPreviewed));

        assertThat(SSSalesContext.getCreditInvoice(iPreviewed).orElseThrow())
            .matches(SSCreditInvoice::isPrinted, "printed")
            .extracting(SSCreditInvoice::getText).isEqualTo("Changed");
    }

    @Test
    void emailActionIsOnlyCreatedForSingleDocument() {
        Runnable iAction = () -> {
        };

        assertThat(SSReportFactory.forSingle(List.of(1), iDocument -> iAction)).isSameAs(iAction);
        assertThat(SSReportFactory.forSingle(List.of(1, 2), iDocument -> iAction)).isNull();
    }

    private static SSInvoice addInvoice() {
        SSInvoice iInvoice = new SSInvoice();

        iInvoice.setLocalDate(LocalDate.of(2025, 6, 1));
        iInvoice.setCustomerNr("C-1");
        iInvoice.setCustomerName("Customer");
        SSSalesContext.addInvoice(iInvoice);
        return iInvoice;
    }
}
