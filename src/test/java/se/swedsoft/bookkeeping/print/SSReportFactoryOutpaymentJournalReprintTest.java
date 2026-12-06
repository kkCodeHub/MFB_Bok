package se.swedsoft.bookkeeping.print;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import se.swedsoft.bookkeeping.data.SSNewCompany;
import se.swedsoft.bookkeeping.data.SSOutpayment;
import se.swedsoft.bookkeeping.data.system.SSCompanyYearContext;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SSReportFactoryOutpaymentJournalReprintTest {

    private SSNewCompany previousCompany;

    @BeforeEach
    void setUp() {
        previousCompany = SSCompanyYearContext.getCurrentCompany();
        SSCompanyYearContext.setCurrentCompany(new SSNewCompany());
    }

    @AfterEach
    void tearDown() {
        SSCompanyYearContext.setCurrentCompany(previousCompany);
    }

    @Test
    void filterOutpaymentsByJournalNumberReturnsOnlyMatchingJournal() {
        SSOutpayment inJournal = outpayment(1, LocalDate.of(2025, 1, 10), "12");
        SSOutpayment otherJournal = outpayment(2, LocalDate.of(2025, 1, 11), "13");
        SSOutpayment noJournal = outpayment(3, LocalDate.of(2025, 1, 12), null);

        List<SSOutpayment> filtered = SSReportFactory.filterOutpaymentsByJournalNumber(
                List.of(inJournal, otherJournal, noJournal), 12);

        assertThat(filtered).extracting(SSOutpayment::getNumber).containsExactly(1);
    }

    @Test
    void filterOutpaymentsByJournalNumberHandlesNullInputs() {
        assertThat(SSReportFactory.filterOutpaymentsByJournalNumber(null, 1)).isEmpty();
        assertThat(SSReportFactory.filterOutpaymentsByJournalNumber(List.of(), null)).isEmpty();
    }

    @Test
    void resolveOutpaymentJournalReprintDateReturnsLatestDate() {
        SSOutpayment first = outpayment(1, LocalDate.of(2025, 1, 10), "1");
        SSOutpayment second = outpayment(2, LocalDate.of(2025, 1, 20), "1");

        assertThat(SSReportFactory.resolveOutpaymentJournalReprintDate(List.of(first, second)))
                .isEqualTo(LocalDate.of(2025, 1, 20));
    }

    private static SSOutpayment outpayment(int number, LocalDate date, String journalNumbers) {
        SSOutpayment outpayment = new SSOutpayment();
        outpayment.setNumber(number);
        outpayment.setLocalDate(date);
        outpayment.setJournalNumbers(journalNumbers);
        return outpayment;
    }
}
