package se.swedsoft.bookkeeping.print;

import org.junit.jupiter.api.Test;
import se.swedsoft.bookkeeping.data.SSAccount;
import se.swedsoft.bookkeeping.data.SSCreditInvoice;
import se.swedsoft.bookkeeping.data.SSInvoice;
import se.swedsoft.bookkeeping.data.SSSupplierCreditInvoice;
import se.swedsoft.bookkeeping.data.SSSupplierInvoice;
import se.swedsoft.bookkeeping.data.SSVoucher;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SSReportFactoryCombinedJournalTest {

    @Test
    void filterInvoicesForCombinedJournalIncludesInvoiceAndCreditInvoiceInPeriod() {
        SSInvoice invoice = invoice(LocalDate.of(2025, 1, 10), false, false);
        SSCreditInvoice creditInvoice = creditInvoice(LocalDate.of(2025, 1, 11), false, false);

        List<SSInvoice> filtered = SSReportFactory.filterInvoicesForCombinedJournal(
                List.of(invoice),
                List.of(creditInvoice),
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2025, 1, 31));

        assertThat(filtered).hasSize(2);
        assertThat(filtered).extracting(SSInvoice::getNumber).containsExactly(1010, 2011);
    }

    @Test
    void filterInvoicesForCombinedJournalExcludesEnteredAndOutOfPeriodButKeepsCancelled() {
        SSInvoice enteredInvoice = invoice(LocalDate.of(2025, 1, 10), true, false);
        SSInvoice cancelledInvoice = invoice(LocalDate.of(2025, 1, 10), false, true);
        SSInvoice outsidePeriodInvoice = invoice(LocalDate.of(2025, 2, 1), false, false);
        SSCreditInvoice enteredCreditInvoice = creditInvoice(LocalDate.of(2025, 1, 10), true, false);
        SSCreditInvoice outsidePeriodCreditInvoice = creditInvoice(LocalDate.of(2025, 2, 1), false, false);
        SSCreditInvoice eligibleCreditInvoice = creditInvoice(LocalDate.of(2025, 1, 12), false, false);

        List<SSInvoice> filtered = SSReportFactory.filterInvoicesForCombinedJournal(
                List.of(enteredInvoice, cancelledInvoice, outsidePeriodInvoice),
                List.of(enteredCreditInvoice, outsidePeriodCreditInvoice, eligibleCreditInvoice),
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2025, 1, 31));

        assertThat(filtered).extracting(SSInvoice::getNumber).containsExactly(1010, 2012);
    }

    @Test
    void filterInvoicesByJournalNumberReturnsInvoicesAndCreditsWithSameJournal() {
        SSInvoice inJournal = invoice(LocalDate.of(2025, 1, 10), true, false);
        SSInvoice otherJournal = invoice(LocalDate.of(2025, 1, 11), true, false);
        SSInvoice noJournal = invoice(LocalDate.of(2025, 1, 12), false, false);
        SSCreditInvoice creditInJournal = creditInvoice(LocalDate.of(2025, 1, 13), true, false);
        inJournal.setJournalNumbers("FA12");
        otherJournal.setJournalNumbers("FA13");
        creditInJournal.setJournalNumbers("FA12");

        List<SSInvoice> filtered = SSReportFactory.filterInvoicesByJournalNumber(
                List.of(inJournal, otherJournal, noJournal), List.of(creditInJournal), 12);

        assertThat(filtered).containsExactly(inJournal, creditInJournal);
    }

    @Test
    void filterInvoicesByJournalNumberHandlesNullInputs() {
        assertThat(SSReportFactory.filterInvoicesByJournalNumber(null, null, 1)).isEmpty();
        assertThat(SSReportFactory.filterInvoicesByJournalNumber(List.of(), List.of(), null)).isEmpty();
    }

    @Test
    void resolveJournalReprintDateReturnsLatestInvoiceDate() {
        SSInvoice first = invoice(LocalDate.of(2025, 1, 10), true, false);
        SSInvoice second = invoice(LocalDate.of(2025, 1, 20), true, false);

        assertThat(SSReportFactory.resolveJournalReprintDate(List.of(first, second)))
                .isEqualTo(LocalDate.of(2025, 1, 20));
    }

    @Test
    void filterInvoicesForCombinedJournalHandlesNullLists() {
        List<SSInvoice> filtered = SSReportFactory.filterInvoicesForCombinedJournal(
                null,
                null,
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2025, 1, 31));

        assertThat(filtered).isEmpty();
    }

    @Test
    void filterInvoicesForCombinedJournalKeepsInvoiceAndCreditAsSeparateEntries() {
        SSInvoice invoice = invoice(LocalDate.of(2025, 1, 10), false, false);
        SSCreditInvoice creditInvoice = creditInvoice(LocalDate.of(2025, 1, 10), false, false);
        invoice.setNumber(1500);
        creditInvoice.setNumber(1500);
        invoice.setCustomerNr("C-1");
        creditInvoice.setCustomerNr("C-1");

        List<SSInvoice> filtered = SSReportFactory.filterInvoicesForCombinedJournal(
                List.of(invoice),
                List.of(creditInvoice),
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2025, 1, 31));

        assertThat(filtered).hasSize(2);
        assertThat(filtered.get(0)).isSameAs(invoice);
        assertThat(filtered.get(1)).isSameAs(creditInvoice);
    }

    @Test
    void registerCombinedJournalEntriesAppliesCommonJournalAndVoucherToBothTypes() {
        SSInvoice invoice = invoice(LocalDate.of(2025, 1, 10), false, false);
        SSCreditInvoice creditInvoice = creditInvoice(LocalDate.of(2025, 1, 11), false, false);
        SSVoucher voucher = new SSVoucher();
        voucher.setNumber(777);
        List<SSInvoice> persisted = new ArrayList<>();

        SSReportFactory.registerCombinedJournalEntries(
                List.of(invoice, creditInvoice),
                "FA777",
                voucher,
                persisted::add);

        assertThat(invoice.getJournalNumbers()).isEqualTo("FA777");
        assertThat(creditInvoice.getJournalNumbers()).isEqualTo("FA777");
        assertThat(invoice.isEntered()).isTrue();
        assertThat(creditInvoice.isEntered()).isTrue();
        assertThat(invoice.getVoucher()).isSameAs(voucher);
        assertThat(creditInvoice.getVoucher()).isSameAs(voucher);
        assertThat(persisted).extracting(SSInvoice::getNumber).containsExactly(1010, 2011);
    }

    @Test
    void registerCombinedJournalEntriesSkipsAlreadyEnteredInvoices() {
        SSInvoice enteredInvoice = invoice(LocalDate.of(2025, 1, 10), true, false);
        SSCreditInvoice eligibleCreditInvoice = creditInvoice(LocalDate.of(2025, 1, 12), false, false);
        SSVoucher voucher = new SSVoucher();
        List<SSInvoice> persisted = new ArrayList<>();

        SSReportFactory.registerCombinedJournalEntries(
                List.of(enteredInvoice, eligibleCreditInvoice),
                "FA778",
                voucher,
                persisted::add);

        assertThat(enteredInvoice.getJournalNumbers()).isNull();
        assertThat(eligibleCreditInvoice.getJournalNumbers()).isEqualTo("FA778");
        assertThat(persisted).extracting(SSInvoice::getNumber).containsExactly(2012);
    }

    @Test
    void registerCombinedJournalEntriesRegistersCancelledInvoicesToo() {
        SSInvoice cancelledInvoice = invoice(LocalDate.of(2025, 1, 10), false, true);
        SSCreditInvoice cancelledCreditInvoice = creditInvoice(LocalDate.of(2025, 1, 11), false, true);
        SSInvoice eligibleInvoice = invoice(LocalDate.of(2025, 1, 12), false, false);
        SSVoucher voucher = new SSVoucher();
        List<SSInvoice> persisted = new ArrayList<>();

        SSReportFactory.registerCombinedJournalEntries(
                List.of(cancelledInvoice, cancelledCreditInvoice, eligibleInvoice),
                "FA779",
                voucher,
                persisted::add);

        assertThat(cancelledInvoice.getJournalNumbers()).isEqualTo("FA779");
        assertThat(cancelledCreditInvoice.getJournalNumbers()).isEqualTo("FA779");
        assertThat(eligibleInvoice.getJournalNumbers()).isEqualTo("FA779");
        assertThat(cancelledInvoice.isEntered()).isTrue();
        assertThat(cancelledCreditInvoice.isEntered()).isTrue();
        assertThat(eligibleInvoice.isEntered()).isTrue();
        assertThat(persisted).extracting(SSInvoice::getNumber).containsExactly(1010, 2011, 1012);
    }

    @Test
    void canRegisterCombinedJournalBlocksWhenNoOutputWasProduced() {
        final boolean[] messageShown = {false};

        boolean canRegister = SSReportFactory.canRegisterCombinedJournal(false, () -> messageShown[0] = true);

        assertThat(canRegister).isFalse();
        assertThat(messageShown[0]).isTrue();
    }

    @Test
    void canRegisterCombinedJournalAllowsPostingAfterOutputWasProduced() {
        final boolean[] messageShown = {false};

        boolean canRegister = SSReportFactory.canRegisterCombinedJournal(true, () -> messageShown[0] = true);

        assertThat(canRegister).isTrue();
        assertThat(messageShown[0]).isFalse();
    }

    @Test
    void buildInpaymentJournalVoucherDescriptionIncludesUniqueInvoiceNumbers() {
        String description = SSReportFactory.buildInpaymentJournalVoucherDescription(77, List.of(1001, 1002, 1003));

        assertThat(description).isEqualTo("Inbetalningsjournal 77, Faktura 1001, 1002, 1003");
    }

    @Test
    void buildInpaymentJournalVoucherDescriptionFallsBackWhenNoInvoiceNumbersExist() {
        String description = SSReportFactory.buildInpaymentJournalVoucherDescription(78, List.of());

        assertThat(description).isEqualTo("Inbetalningsjournal 78");
    }

    @Test
    void generateJournalVouchersSkipsCancelledAndKeepsOrder() {
        SSInvoice cancelled = invoice(LocalDate.of(2025, 1, 10), false, true);
        SSInvoice first = invoice(LocalDate.of(2025, 1, 11), false, false);
        SSCreditInvoice second = creditInvoice(LocalDate.of(2025, 1, 12), false, false);
        List<SSInvoice> generatedFor = new ArrayList<>();

        List<SSReportFactory.JournalDocumentVoucher<SSInvoice>> vouchers = SSReportFactory.generateJournalVouchers(
                List.of(cancelled, first, second),
                SSInvoice::isCancelled,
                document -> {
                    generatedFor.add(document);
                    return voucher("100.00", "100.00");
                });

        assertThat(generatedFor).containsExactly(first, second);
        assertThat(vouchers).extracting(SSReportFactory.JournalDocumentVoucher::document)
                .containsExactly(first, second);
    }

    @Test
    void findUnbalancedJournalVouchersAcceptsExactlyBalancedVoucher() {
        SSInvoice invoice = invoice(LocalDate.of(2025, 1, 10), false, false);

        List<SSReportFactory.JournalDocumentVoucher<SSInvoice>> unbalanced =
                SSReportFactory.findUnbalancedJournalVouchers(List.of(
                        new SSReportFactory.JournalDocumentVoucher<>(invoice, voucher("125.00", "125"))));

        assertThat(unbalanced).isEmpty();
    }

    @Test
    void findUnbalancedJournalVouchersRejectsOneOreDifference() {
        SSInvoice invoice = invoice(LocalDate.of(2025, 1, 10), false, false);

        List<SSReportFactory.JournalDocumentVoucher<SSInvoice>> unbalanced =
                SSReportFactory.findUnbalancedJournalVouchers(List.of(
                        new SSReportFactory.JournalDocumentVoucher<>(invoice, voucher("125.00", "124.99"))));

        assertThat(unbalanced).extracting(SSReportFactory.JournalDocumentVoucher::document)
                .containsExactly(invoice);
    }

    @Test
    void findUnbalancedJournalVouchersListsAllUnbalancedDocuments() {
        SSInvoice balanced = invoice(LocalDate.of(2025, 1, 10), false, false);
        SSInvoice unbalancedInvoice = invoice(LocalDate.of(2025, 1, 11), false, false);
        SSCreditInvoice unbalancedCredit = creditInvoice(LocalDate.of(2025, 1, 12), false, false);

        List<SSReportFactory.JournalDocumentVoucher<SSInvoice>> unbalanced =
                SSReportFactory.findUnbalancedJournalVouchers(List.of(
                        new SSReportFactory.JournalDocumentVoucher<>(balanced, voucher("10.00", "10.00")),
                        new SSReportFactory.JournalDocumentVoucher<>(unbalancedInvoice, voucher("10.00", "9.00")),
                        new SSReportFactory.JournalDocumentVoucher<SSInvoice>(
                                unbalancedCredit, voucher("8.00", "8.01"))));

        assertThat(unbalanced).extracting(SSReportFactory.JournalDocumentVoucher::document)
                .containsExactly(unbalancedInvoice, unbalancedCredit);
    }

    @Test
    void buildJournalBalanceErrorListDescribesEachCustomerDocument() {
        SSInvoice invoice = invoice(LocalDate.of(2025, 1, 11), false, false);
        SSCreditInvoice creditInvoice = creditInvoice(LocalDate.of(2025, 1, 12), false, false);

        String list = SSReportFactory.buildJournalBalanceErrorList(
                List.of(
                        new SSReportFactory.JournalDocumentVoucher<>(invoice, voucher("10.00", "9.00")),
                        new SSReportFactory.JournalDocumentVoucher<SSInvoice>(
                                creditInvoice, voucher("8.00", "8.01"))),
                SSReportFactory::describeCustomerJournalDocument,
                "invoicejournal.validation.row");

        assertThat(list).isEqualTo(
                "Faktura 1011: debet 10.00, kredit 9.00<br>"
                        + "Kreditfaktura 2012: debet 8.00, kredit 8.01<br>");
    }

    @Test
    void findUnbalancedJournalVouchersWorksForSupplierInvoices() {
        SSSupplierInvoice supplierInvoice = new SSSupplierInvoice(true);
        supplierInvoice.setNumber(3001);
        SSSupplierCreditInvoice supplierCreditInvoice = new SSSupplierCreditInvoice();
        supplierCreditInvoice.setNumber(4001);

        List<SSReportFactory.JournalDocumentVoucher<SSSupplierInvoice>> unbalanced =
                SSReportFactory.findUnbalancedJournalVouchers(List.of(
                        new SSReportFactory.JournalDocumentVoucher<>(supplierInvoice, voucher("50.00", "50.00")),
                        new SSReportFactory.JournalDocumentVoucher<SSSupplierInvoice>(
                                supplierCreditInvoice, voucher("50.00", "49.99"))));

        assertThat(unbalanced).extracting(SSReportFactory.JournalDocumentVoucher::document)
                .containsExactly(supplierCreditInvoice);
        assertThat(SSReportFactory.describeSupplierJournalDocument(supplierCreditInvoice))
                .isEqualTo("Kreditfaktura 4001");
    }

    private static SSVoucher voucher(String debet, String credit) {
        SSVoucher voucher = new SSVoucher();
        voucher.addVoucherRow(new SSAccount(1510), new BigDecimal(debet), null);
        voucher.addVoucherRow(new SSAccount(3010), null, new BigDecimal(credit));
        return voucher;
    }

    private static SSInvoice invoice(LocalDate date, boolean entered, boolean cancelled) {
        SSInvoice invoice = new SSInvoice();
        invoice.setNumber(1000 + date.getDayOfMonth());
        invoice.setLocalDate(date);
        invoice.setEntered(entered);
        invoice.setCancelled(cancelled);
        return invoice;
    }

    private static SSCreditInvoice creditInvoice(LocalDate date, boolean entered, boolean cancelled) {
        SSCreditInvoice creditInvoice = new SSCreditInvoice();
        creditInvoice.setNumber(2000 + date.getDayOfMonth());
        creditInvoice.setLocalDate(date);
        creditInvoice.setEntered(entered);
        creditInvoice.setCancelled(cancelled);
        return creditInvoice;
    }
}
