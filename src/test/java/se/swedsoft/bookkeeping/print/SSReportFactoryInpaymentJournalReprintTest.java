package se.swedsoft.bookkeeping.print;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import se.swedsoft.bookkeeping.data.SSInpayment;
import se.swedsoft.bookkeeping.data.SSNewCompany;
import se.swedsoft.bookkeeping.data.system.SSCompanyYearContext;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SSReportFactoryInpaymentJournalReprintTest {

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
    void filterInpaymentsByJournalNumberReturnsOnlyMatchingJournal() {
        SSInpayment inJournal = inpayment(1, LocalDate.of(2025, 1, 10), "12");
        SSInpayment otherJournal = inpayment(2, LocalDate.of(2025, 1, 11), "13");
        SSInpayment noJournal = inpayment(3, LocalDate.of(2025, 1, 12), null);

        List<SSInpayment> filtered = SSReportFactory.filterInpaymentsByJournalNumber(
                List.of(inJournal, otherJournal, noJournal), 12);

        assertThat(filtered).extracting(SSInpayment::getNumber).containsExactly(1);
    }

    @Test
    void filterInpaymentsByJournalNumberHandlesNullInputs() {
        assertThat(SSReportFactory.filterInpaymentsByJournalNumber(null, 1)).isEmpty();
        assertThat(SSReportFactory.filterInpaymentsByJournalNumber(List.of(), null)).isEmpty();
    }

    @Test
    void resolveInpaymentJournalReprintDateReturnsLatestDate() {
        SSInpayment first = inpayment(1, LocalDate.of(2025, 1, 10), "1");
        SSInpayment second = inpayment(2, LocalDate.of(2025, 1, 20), "1");

        assertThat(SSReportFactory.resolveInpaymentJournalReprintDate(List.of(first, second)))
                .isEqualTo(LocalDate.of(2025, 1, 20));
    }

    private static SSInpayment inpayment(int number, LocalDate date, String journalNumbers) {
        SSInpayment inpayment = new SSInpayment();
        inpayment.setNumber(number);
        inpayment.setLocalDate(date);
        inpayment.setJournalNumbers(journalNumbers);
        return inpayment;
    }
}
