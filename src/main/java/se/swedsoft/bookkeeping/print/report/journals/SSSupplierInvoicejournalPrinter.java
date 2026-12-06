package se.swedsoft.bookkeeping.print.report.journals;


import se.swedsoft.bookkeeping.calc.math.SSSupplierInvoiceMath;
import se.swedsoft.bookkeeping.data.SSInvoice;
import se.swedsoft.bookkeeping.data.SSSupplierCreditInvoice;
import se.swedsoft.bookkeeping.data.SSSupplierInvoice;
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
public class SSSupplierInvoicejournalPrinter extends SSPrinter {

    private Integer iNumber;

    private List<SSSupplierInvoice> iInvoices;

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
    public SSSupplierInvoicejournalPrinter(List<SSSupplierInvoice> iInvoices, Integer iNumber,
            LocalDate iDate, boolean iRegenerateRows) {
        this(iInvoices, iNumber, iDate);
        this.iRegenerateRows = iRegenerateRows;
    }

    /**
     *
     * @param iInvoices
     * @param iNumber
     * @param iDate
     */
    public SSSupplierInvoicejournalPrinter(List<SSSupplierInvoice> iInvoices, Integer iNumber,
            LocalDate iDate) {
        this.iInvoices = iInvoices;
        this.iNumber = iNumber;

        setPageHeader("header_period.jrxml");
        setColumnHeader("journals/supplierinvoicejournal.jrxml");
        setDetail("journals/supplierinvoicejournal.jrxml");
        setSummary("journals/supplierinvoicejournal.jrxml");

        addParameter("periodTitle",
                iBundle.getString("supplierinvoicejournal.periodtitle"));
        addParameter("periodText", iDate == null ? null : SSDateUtil.toDate(iDate));
    }

    /**
     * Gets the title file for this repport
     *
     */
    @Override
    public String getTitle() {
        return String.format(iBundle.getString("supplierinvoicejournal.title"), iNumber);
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

        SSDefaultTableModel<SSSupplierInvoice> iModel = new SSDefaultTableModel<>() {

            DateFormat iFormat = DateFormat.getDateInstance(DateFormat.SHORT);

            @Override
            public Class<?> getType() {
                return SSInvoice.class;
            }

            public Object getValueAt(int rowIndex, int columnIndex) {
                Object value = null;

                SSSupplierInvoice iInvoice = getObject(rowIndex);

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
                        value = toSignedJournalAmount(iInvoice, SSSupplierInvoiceMath.getTotalSum(iInvoice));
                    }
                    break;

                case 7:
                    if (iInvoice.isCancelled()) {
                        value = BigDecimal.ZERO;
                    } else {
                        value = toSignedJournalAmount(iInvoice, iInvoice.getTaxSum());
                    }
                    break;

                case 8:
                    BigDecimal iTotalSum = toSignedJournalAmount(iInvoice, SSSupplierInvoiceMath.getTotalSum(iInvoice));

                    if (iInvoice.isCancelled()) {
                        value = BigDecimal.ZERO;
                    } else {
                        value = SSSupplierInvoiceMath.convertToLocal(iInvoice, iTotalSum);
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

        iModel.addColumn("supplierinvoice.number");
        iModel.addColumn("supplierinvoice.suppliernr");
        iModel.addColumn("supplierinvoice.suppliername");
        iModel.addColumn("supplierinvoice.date");
        iModel.addColumn("supplierinvoice.currency");
        iModel.addColumn("supplierinvoice.currencyrate");
        iModel.addColumn("supplierinvoice.sum");
        iModel.addColumn("supplierinvoice.tax");
        iModel.addColumn("supplierinvoice.localsum");
        iModel.addColumn("supplierinvoice.cancelled");

        iModel.addColumn("journal.rows");

        iModel.setObjects(iInvoices);

        return iModel;
    }

    private String getDocumentType(SSSupplierInvoice iInvoice) {
        if (iInvoice instanceof SSSupplierCreditInvoice) {
            return iBundle.getString("supplierinvoicejournal.documenttype.creditinvoice");
        }
        return iBundle.getString("supplierinvoicejournal.documenttype.invoice");
    }

    private String getDocumentReference(SSSupplierInvoice iInvoice) {
        String iSupplierText = String.format("%s %s",
                iInvoice.getSupplierNr() == null ? "" : iInvoice.getSupplierNr(),
                iInvoice.getSupplierName() == null ? "" : iInvoice.getSupplierName()).trim();
        if (iInvoice instanceof SSSupplierCreditInvoice) {
            Integer iCreditingNr = ((SSSupplierCreditInvoice) iInvoice).getCreditingNr();
            if (iCreditingNr != null) {
                if (iSupplierText.isEmpty()) {
                    return String.format(iBundle.getString("supplierinvoicejournal.reference.crediting"), iCreditingNr);
                }
                return String.format("%s - %s",
                        String.format(iBundle.getString("supplierinvoicejournal.reference.crediting"), iCreditingNr),
                        iSupplierText);
            }
        }
        return iSupplierText;
    }

    private static BigDecimal toSignedJournalAmount(SSSupplierInvoice iInvoice, BigDecimal iAmount) {
        if (iAmount == null) {
            return null;
        }
        if (iInvoice instanceof SSSupplierCreditInvoice) {
            return iAmount.negate();
        }
        return iAmount;
    }

    private class SSVoucherPrinter extends SSPrinter {

        private SSDefaultTableModel<SSVoucherRow> iModel;
        private SSSupplierInvoice iCurrentInvoice;

        /**
         *
         */
        public SSVoucherPrinter() {
            setMargins(0, 0, 0, 0);

            setDetail("journals/supplierinvoicejournal.rows.jrxml");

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
        public void setInvoice(SSSupplierInvoice iInvoice) {
            this.iCurrentInvoice = iInvoice;
            iModel.setObjects((iRegenerateRows
                    ? SSSupplierJournalVoucherResolver.generateVoucher(iInvoice)
                    : SSSupplierJournalVoucherResolver.resolveVoucher(iInvoice)).getRows());
        }

        @Override
        public String toString() {
            final StringBuilder sb = new StringBuilder();

            sb.append(
                    "se.swedsoft.bookkeeping.print.report.journals.SSSupplierInvoicejournalPrinter.SSVoucherPrinter");
            sb.append("{iModel=").append(iModel);
            sb.append('}');
            return sb.toString();
        }
    }

    @Override
    public String toString() {
        final StringBuilder sb = new StringBuilder();

        sb.append(
                "se.swedsoft.bookkeeping.print.report.journals.SSSupplierInvoicejournalPrinter");
        sb.append("{iDataSource=").append(iDataSource);
        sb.append(", iInvoices=").append(iInvoices);
        sb.append(", iNumber=").append(iNumber);
        sb.append(", iPrinter=").append(iPrinter);
        sb.append('}');
        return sb.toString();
    }
}
