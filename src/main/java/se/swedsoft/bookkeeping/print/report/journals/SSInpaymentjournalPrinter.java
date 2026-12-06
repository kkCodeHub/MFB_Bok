package se.swedsoft.bookkeeping.print.report.journals;


import se.swedsoft.bookkeeping.calc.math.SSInpaymentMath;
import se.swedsoft.bookkeeping.data.SSInpayment;
import se.swedsoft.bookkeeping.data.SSInvoice;
import se.swedsoft.bookkeeping.data.SSVoucherRow;
import se.swedsoft.bookkeeping.gui.util.model.SSDefaultTableModel;
import se.swedsoft.bookkeeping.print.SSPrinter;
import se.swedsoft.bookkeeping.print.util.SSDefaultJasperDataSource;
import se.swedsoft.bookkeeping.util.SSDateUtil;

import java.time.LocalDate;
import java.text.DateFormat;
import java.util.Collections;
import java.util.List;


/**
 * Date: 2006-mar-03
 * Time: 15:32:42
 */
public class SSInpaymentjournalPrinter extends SSPrinter {

    private Integer iNumber;

    private List<SSInpayment> iInpayments;

    private boolean iRegenerateRows;

    private SSVoucherPrinter iPrinter;

    private SSDefaultJasperDataSource iDataSource;

    /**
     * Creates a journal report that regenerates the voucher rows per inpayment instead of using
     * the stored ones. Used when reprinting an already registered journal.
     *
     * @param iInpayments the inpayments in the journal
     * @param iNumber the journal number
     * @param iDate the date shown in the page header
     * @param iRegenerateRows true to always regenerate voucher rows per inpayment
     */
    public SSInpaymentjournalPrinter(List<SSInpayment> iInpayments, Integer iNumber, LocalDate iDate,
                                     boolean iRegenerateRows) {
        this(iInpayments, iNumber, iDate);
        this.iRegenerateRows = iRegenerateRows;
    }

    /**
     *
     * @param iInpayments
     * @param iNumber
     * @param iDate
     */
    public SSInpaymentjournalPrinter(List<SSInpayment> iInpayments, Integer iNumber, LocalDate iDate) {
        this.iInpayments = iInpayments;
        this.iNumber = iNumber;

        setPageHeader("header_period.jrxml");
        setColumnHeader("journals/inpaymentjournal.jrxml");
        setDetail("journals/inpaymentjournal.jrxml");
        setSummary("journals/inpaymentjournal.jrxml");

        addParameter("periodTitle", iBundle.getString("inpaymentjournal.periodtitle"));
        addParameter("periodText", iDate == null ? null : SSDateUtil.toDate(iDate));
    }

    /**
     * Gets the title file for this repport
     *
     */
    @Override
    public String getTitle() {
        return String.format(iBundle.getString("inpaymentjournal.title"), iNumber);
    }

    /**
     * @return SSDefaultTableModel
     */
    @Override
    protected SSDefaultTableModel getModel() {
        // Get all invoices

        iPrinter = new SSVoucherPrinter();
        iPrinter.generateReport();

        addParameter("Report", iPrinter.getReport());
        addParameter("Parameters", iPrinter.getParameters());

        iDataSource = new SSDefaultJasperDataSource(iPrinter.getModel());

        // Sort the invoices
        Collections.sort(iInpayments, (o1, o2) -> o1.getNumber() - o2.getNumber());

        SSDefaultTableModel<SSInpayment> iModel = new SSDefaultTableModel<>() {

            DateFormat iFormat = DateFormat.getDateInstance(DateFormat.SHORT);

            @Override
            public Class<?> getType() {
                return SSInvoice.class;
            }

            public Object getValueAt(int rowIndex, int columnIndex) {
                Object value = null;

                SSInpayment iInpayment = getObject(rowIndex);

                switch (columnIndex) {
                case 0:
                    value = iInpayment.getNumber();
                    break;

                case 1:
                    value = iInpayment.getText();
                    break;

                case 2:
                    value = se.swedsoft.bookkeeping.util.SSDateUtil.toDate(iInpayment.getLocalDate());
                    break;

                case 3:
                    value = SSInpaymentMath.getSum(iInpayment);
                    break;

                case 4:
                    iPrinter.setInpayment(iInpayment);

                    iDataSource.reset();

                    value = iDataSource;
                    break;
                }

                return value;
            }
        };

        iModel.addColumn("inpayment.number");
        iModel.addColumn("inpayment.text");
        iModel.addColumn("inpayment.date");
        iModel.addColumn("inpayment.sum");

        iModel.addColumn("journal.rows");

        iModel.setObjects(iInpayments);

        return iModel;
    }

    private class SSVoucherPrinter extends SSPrinter {

        private SSDefaultTableModel<SSVoucherRow> iModel;

        /**
         *
         */
        public SSVoucherPrinter() {
            setMargins(0, 0, 0, 0);

            setDetail("journals/inpaymentjournal.rows.jrxml");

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
         * @param iInpayment
         */
        public void setInpayment(SSInpayment iInpayment) {

            iModel.setObjects((iRegenerateRows
                    ? new SSInpayment(iInpayment).generateVoucher()
                    : iInpayment.getVoucher()).getRows());
        }

        @Override
        public String toString() {
            final StringBuilder sb = new StringBuilder();

            sb.append(
                    "se.swedsoft.bookkeeping.print.report.journals.SSInpaymentjournalPrinter.SSVoucherPrinter");
            sb.append("{iModel=").append(iModel);
            sb.append('}');
            return sb.toString();
        }
    }

    @Override
    public String toString() {
        final StringBuilder sb = new StringBuilder();

        sb.append(
                "se.swedsoft.bookkeeping.print.report.journals.SSInpaymentjournalPrinter");
        sb.append("{iDataSource=").append(iDataSource);
        sb.append(", iInpayments=").append(iInpayments);
        sb.append(", iNumber=").append(iNumber);
        sb.append(", iPrinter=").append(iPrinter);
        sb.append('}');
        return sb.toString();
    }
}
