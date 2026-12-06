package se.swedsoft.bookkeeping.print;

import org.junit.jupiter.api.Test;
import se.swedsoft.bookkeeping.data.SSSupplierCreditInvoice;
import se.swedsoft.bookkeeping.data.SSSupplierInvoice;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SSReportFactorySupplierJournalReprintTest {

    @Test
    void filterSupplierInvoicesByJournalNumberReturnsInvoicesAndCreditsWithSameJournal() {
        SSSupplierInvoice inJournal = invoice(LocalDate.of(2025, 1, 10), "12");
        SSSupplierInvoice otherJournal = invoice(LocalDate.of(2025, 1, 11), "13");
        SSSupplierInvoice noJournal = invoice(LocalDate.of(2025, 1, 12), null);
        SSSupplierCreditInvoice creditInJournal = new SSSupplierCreditInvoice(true);
        creditInJournal.setJournalNumbers("12");
        inJournal.setNumber(1);
        otherJournal.setNumber(2);
        noJournal.setNumber(3);
        creditInJournal.setNumber(4);

        List<SSSupplierInvoice> filtered = SSReportFactory.filterSupplierInvoicesByJournalNumber(
                List.of(inJournal, otherJournal, noJournal), List.of(creditInJournal), 12);

        assertThat(filtered).extracting(SSSupplierInvoice::getNumber).containsExactly(1, 4);
    }

    @Test
    void filterSupplierInvoicesByJournalNumberHandlesNullInputs() {
        assertThat(SSReportFactory.filterSupplierInvoicesByJournalNumber(null, null, 1)).isEmpty();
        assertThat(SSReportFactory.filterSupplierInvoicesByJournalNumber(List.of(), List.of(), null)).isEmpty();
    }

    @Test
    void resolveSupplierJournalReprintDateReturnsLatestInvoiceDate() {
        SSSupplierInvoice first = invoice(LocalDate.of(2025, 1, 10), "1");
        SSSupplierInvoice second = invoice(LocalDate.of(2025, 1, 20), "1");

        assertThat(SSReportFactory.resolveSupplierJournalReprintDate(List.of(first, second)))
                .isEqualTo(LocalDate.of(2025, 1, 20));
    }

    private static SSSupplierInvoice invoice(LocalDate date, String journalNumbers) {
        SSSupplierInvoice invoice = new SSSupplierInvoice(true);
        invoice.setLocalDate(date);
        invoice.setJournalNumbers(journalNumbers);
        return invoice;
    }
}
