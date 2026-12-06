package se.swedsoft.bookkeeping.print.report.journals;


import se.swedsoft.bookkeeping.calc.math.SSInvoiceMath;
import se.swedsoft.bookkeeping.data.SSCreditInvoice;
import se.swedsoft.bookkeeping.data.SSInvoice;
import se.swedsoft.bookkeeping.data.SSVoucherRow;
import se.swedsoft.bookkeeping.gui.util.model.SSDefaultTableModel;
import se.swedsoft.bookkeeping.print.SSPrinter;
import se.swedsoft.bookkeeping.print.util.SSDefaultJasperDataSource;
import se.swedsoft.bookkeeping.util.SSDateUtil;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.text.DateFormat;
import java.util.Collections;
import java.util.List;


/**
 * Date: 2006-mar-03
 * Time: 15:32:42
 */
public class SSInvoicejournalPrinter extends SSPrinter {

    private Integer iNumber;

    private List<SSInvoice> iInvoices;

    private boolean iRegenerateRows;

    private SSVoucherPrinter iPrinter;

    private SSDefaultJasperDataSource iDataSource;

    /**
     * Creates a journal report that regenerates the voucher rows per invoice instead of using
     * the stored combined journal voucher. Used when reprinting an already registered journal.
     *
     * @param iInvoices the invoices in the journal
     * @param iNumber   the journal number
     * @param iDate     the date shown in the page header
     * @param iRegenerateRows true to always regenerate voucher rows per invoice
     */
    public SSInvoicejournalPrinter(List<SSInvoice> iInvoices, Integer iNumber, LocalDate iDate,
                                   boolean iRegenerateRows) {
        this(iInvoices, iNumber, iDate);
        this.iRegenerateRows = iRegenerateRows;
    }

    /**
     *
     * @param iInvoices
     * @param iNumber
     * @param iDate
     */
    public SSInvoicejournalPrinter(List<SSInvoice> iInvoices, Integer iNumber, LocalDate iDate) {
        this.iInvoices = iInvoices;
        this.iNumber = iNumber;

        setPageHeader("header_period.jrxml");
        setColumnHeader("journals/invoicejournal.jrxml");
        setDetail("journals/invoicejournal.jrxml");
        setSummary("journals/invoicejournal.jrxml");

        addParameter("periodTitle", iBundle.getString("invoicejournal.periodtitle"));
        addParameter("periodText", iDate == null ? null : SSDateUtil.toDate(iDate));
    }

    /**
     * Gets the title file for this repport
     *
     */
    @Override
    public String getTitle() {
        return String.format(iBundle.getString("invoicejournal.title"), iNumber);
    }

    /**
     * @return SSDefaultTableModel
     */
    @Override
    protected SSDefaultTableModel getModel() {
        iPrinter = new SSVoucherPrinter();
        iPrinter.generateReport();

        addParameter("Report", iPrinter.getReport());
        addParameter("Parameters", iPrinter.getParameters());

        iDataSource = new SSDefaultJasperDataSource(iPrinter.getModel());

        // Sort the invoices
        Collections.sort(iInvoices, (o1, o2) -> o1.getNumber() - o2.getNumber());

        SSDefaultTableModel<SSInvoice> iModel = new SSDefaultTableModel<>() {

            DateFormat iFormat = DateFormat.getDateInstance(DateFormat.SHORT);

            @Override
            public Class<?> getType() {
                return SSInvoice.class;
            }

            public Object getValueAt(int rowIndex, int columnIndex) {
                Object value = null;

                SSInvoice iInvoice = getObject(rowIndex);

                switch (columnIndex) {
                case 0:
                    value = iInvoice.getNumber();
                    break;

                case 1:
                    value = getDocumentType(iInvoice);
                    break;

                case 2:
                    value = getDocumentReference(iInvoice);
                    break;

                case 3:
                    value = iInvoice.getLocalDate() == null
                            ? null
                            : iFormat.format(se.swedsoft.bookkeeping.util.SSDateUtil.toDate(iInvoice.getLocalDate()));
                    break;

                case 4:
                    value = iInvoice.getCurrency() == null
                            ? null
                            : iInvoice.getCurrency().getName();
                    break;

                case 5:
                    value = iInvoice.getCurrencyRate();
                    break;

                case 6:
                   if (iInvoice.isCancelled()) {
                       value = BigDecimal.ZERO;
                   } else {
                       value = toSignedJournalAmount(iInvoice, SSInvoiceMath.getTotalSum(iInvoice));
                   }
                    break;

                case 7:
                   if (iInvoice.isCancelled()) {
                       value = BigDecimal.ZERO;
                   } else {
                       value = toSignedJournalAmount(iInvoice, SSInvoiceMath.getTotalTaxSum(iInvoice));
                   }
                   break;

                case 8:
                   BigDecimal iTotalSum = toSignedJournalAmount(iInvoice, SSInvoiceMath.getTotalSum(iInvoice));
                   if (iInvoice.isCancelled()) {
                       value = BigDecimal.ZERO;
                   } else {
                       value = SSInvoiceMath.convertToLocal(iInvoice, iTotalSum);
                   }
                   break;

                case 9:
                   value = iInvoice.isCancelled();
                   break;

                case 10:
                   iPrinter.setInvoice(iInvoice);

                   iDataSource.reset();

                    value = iDataSource;
                    break;
                }

                return value;
            }
        };

        iModel.addColumn("invoice.number");
        iModel.addColumn("invoice.customernr");
        iModel.addColumn("invoice.customername");
        iModel.addColumn("invoice.date");
        iModel.addColumn("invoice.currency");
        iModel.addColumn("invoice.currencyrate");
        iModel.addColumn("invoice.sum");
        iModel.addColumn("invoice.tax");
        iModel.addColumn("invoice.localsum");
        iModel.addColumn("invoice.cancelled");

        iModel.addColumn("journal.rows");

        iModel.setObjects(iInvoices);

        return iModel;
    }

    private String getDocumentType(SSInvoice iInvoice) {
        if (iInvoice instanceof SSCreditInvoice) {
            return iBundle.getString("invoicejournal.documenttype.creditinvoice");
        }
        return iBundle.getString("invoicejournal.documenttype.invoice");
    }

    static BigDecimal toSignedJournalAmount(SSInvoice iInvoice, BigDecimal iAmount) {
        if (iAmount == null) {
            return null;
        }
        if (iInvoice instanceof SSCreditInvoice) {
            return iAmount.negate();
        }
        return iAmount;
    }

    private String getDocumentReference(SSInvoice iInvoice) {
        String iCustomerText = String.format("%s %s",
                iInvoice.getCustomerNr() == null ? "" : iInvoice.getCustomerNr(),
                iInvoice.getCustomerName() == null ? "" : iInvoice.getCustomerName()).trim();
        if (iInvoice instanceof SSCreditInvoice) {
            Integer iCreditingNr = ((SSCreditInvoice) iInvoice).getCreditingNr();
            if (iCreditingNr != null) {
                if (iCustomerText.isEmpty()) {
                    return String.format(iBundle.getString("invoicejournal.reference.crediting"), iCreditingNr);
                }
                return String.format("%s - %s",
                        String.format(iBundle.getString("invoicejournal.reference.crediting"), iCreditingNr),
                        iCustomerText);
            }
        }
        return iCustomerText;
    }

    private class SSVoucherPrinter extends SSPrinter {

        private SSDefaultTableModel<SSVoucherRow> iModel;
        private SSInvoice iCurrentInvoice;

        /**
         *
         */
        public SSVoucherPrinter() {
            setMargins(0, 0, 0, 0);

            setDetail("journals/invoicejournal.rows.jrxml");

            iModel = new SSDefaultTableModel<>() {

                DateFormat iFormat = DateFormat.getDateInstance(DateFormat.SHORT);

                @Override
                public Class<?> getType() {
                    return SSVoucherRow.class;
                }

                public Object getValueAt(int rowIndex, int columnIndex) {
                    Object value = null;

                    SSVoucherRow iRow = getObject(rowIndex);

                    switch (columnIndex) {
                    case 0:
                        value = iRow.getAccount() == null
                                ? null
                                : iRow.getAccount().getNumber();
                        break;

                    case 1:
                        value = iRow.getAccount() == null
                                ? null
                                : iRow.getAccount().getDescription();
                        break;

                    case 2:
                        value = iRow.getDebet();
                        break;

                    case 3:
                        value = iRow.getCredit();
                        break;

                    case 4:
                        value = iRow.getProject() == null
                                ? null
                                : iRow.getProject().getNumber();
                        break;

                    case 5:
                        value = iRow.getResultUnit() == null
                                ? null
                                : iRow.getResultUnit().getNumber();
                        break;

                    case 6:
                        value = iCurrentInvoice.isCancelled();
                        break;

                    }

                    return value;
                }
            };

            iModel.addColumn("row.account");
            iModel.addColumn("row.description");
            iModel.addColumn("row.debet");
            iModel.addColumn("row.credet");
            iModel.addColumn("row.project");
            iModel.addColumn("row.resultunit");
            iModel.addColumn("row.cancelled");
        }

        /**
         * Gets the data model for this report
         *
         * @return SSDefaultTableModel
         */
        @Override
        protected SSDefaultTableModel getModel() {
            return iModel;
        }

        /**
         * Gets the title for this report
         *
         * @return The title
         */
        @Override
        public String getTitle() {
            return null;
        }

        /**
         *
         * @param iInvoice
         */
        public void setInvoice(SSInvoice iInvoice) {
            iCurrentInvoice = iInvoice;
            iModel.setObjects((iRegenerateRows
                    ? SSCustomerJournalVoucherResolver.generateVoucher(iInvoice)
                    : SSCustomerJournalVoucherResolver.resolveVoucher(iInvoice)).getRows());
        }

        @Override
        public String toString() {
            final StringBuilder sb = new StringBuilder();

            sb.append(
                    "se.swedsoft.bookkeeping.print.report.journals.SSInvoicejournalPrinter.SSVoucherPrinter");
            sb.append("{iModel=").append(iModel);
            sb.append('}');
            return sb.toString();
        }
    }

    @Override
    public String toString() {
        final StringBuilder sb = new StringBuilder();

        sb.append("se.swedsoft.bookkeeping.print.report.journals.SSInvoicejournalPrinter");
        sb.append("{iDataSource=").append(iDataSource);
        sb.append(", iInvoices=").append(iInvoices);
        sb.append(", iNumber=").append(iNumber);
        sb.append(", iPrinter=").append(iPrinter);
        sb.append('}');
        return sb.toString();
    }
}
