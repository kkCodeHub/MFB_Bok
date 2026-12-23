package se.swedsoft.bookkeeping.print;


import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperExportManager;
import org.fribok.bookkeeping.app.Path;
import se.swedsoft.bookkeeping.calc.SSOCRNumber;
import se.swedsoft.bookkeeping.calc.math.*;
import se.swedsoft.bookkeeping.calc.util.SSAutoIncrement;
import se.swedsoft.bookkeeping.calc.util.SSVATUtil;
import se.swedsoft.bookkeeping.data.*;
import se.swedsoft.bookkeeping.data.system.SSAccountingContext;
import se.swedsoft.bookkeeping.data.system.SSInvoiceActionPolicy;
import se.swedsoft.bookkeeping.data.system.SSDB;
import se.swedsoft.bookkeeping.data.system.SSMail;
import se.swedsoft.bookkeeping.gui.SSMainFrame;
import se.swedsoft.bookkeeping.gui.order.SSOrderFrame;
import se.swedsoft.bookkeeping.gui.purchaseorder.SSPurchaseOrderFrame;
import se.swedsoft.bookkeeping.gui.tender.SSTenderFrame;
import se.swedsoft.bookkeeping.gui.util.SSBundle;
import se.swedsoft.bookkeeping.gui.util.dialogs.*;
import se.swedsoft.bookkeeping.gui.voucher.SSVoucherFrame;
import se.swedsoft.bookkeeping.persistence.Repositories;
import se.swedsoft.bookkeeping.print.dialog.*;
import se.swedsoft.bookkeeping.print.report.*;
import se.swedsoft.bookkeeping.print.report.journals.*;
import se.swedsoft.bookkeeping.print.report.sales.*;
import se.swedsoft.bookkeeping.print.util.SSVoucherPrintReference;

import javax.mail.MessagingException;
import javax.swing.*;
import javax.swing.event.InternalFrameAdapter;
import javax.swing.event.InternalFrameEvent;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.text.DateFormat;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import se.swedsoft.bookkeeping.util.SSDateUtil;


/**
 *
 */
public class SSReportFactory {    private static final Logger LOG = LoggerFactory.getLogger(SSReportFactory.class);
    private static final String CUSTOMER_INVOICE_JOURNAL_COUNTER_KEY = "invoicejournal";
    private static final String CUSTOMER_INVOICE_JOURNAL_NUMBER_PREFIX = "FA";
    private static final String SUPPLIER_INVOICE_JOURNAL_COUNTER_KEY = "supplierinvoicejournal";
    private static final String SUPPLIER_CREDIT_INVOICE_JOURNAL_COUNTER_KEY = "suppliercreditinvoicejournal";

    private static final File PDF_FILE_DIR = new File(Path.get(Path.APP_DATA), "pdftoemail");
    private SSReportFactory() {}

    /**
     *
     * @param iMainFrame
     * @param bundle
     * @param pYearData
     */
    public static void buildVoucherReport(final SSMainFrame iMainFrame, final ResourceBundle bundle, final SSNewAccountingYear pYearData) {
        final SSVoucherListDialog iDialog = new SSVoucherListDialog(iMainFrame);

        iDialog.setLocalDateFrom(pYearData.getLocalFrom());
        iDialog.setLocalDateTo(pYearData.getLocalTo());
        iDialog.setLocationRelativeTo(iMainFrame);
        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }
        final List<SSVoucher> iVouchers = iDialog.getElementsToPrint();
        if (iVouchers.isEmpty()) {
            new SSInformationDialog(iMainFrame, "voucherlistreport.dialog.norows");
            return;
        }
        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        DateFormat iFormat = DateFormat.getDateInstance(DateFormat.SHORT);

                        SSVoucherListPrinter iPrinter = new SSVoucherListPrinter(iVouchers);

                        if (iDialog.isDateSelected()) {
                            LocalDate iDateFrom = iDialog.getLocalDateFrom();
                            LocalDate iDateTo = iDialog.getLocalDateTo();

                            iPrinter.addParameter("periodTitle",
                                    String.format(
                                    SSBundle.getBundle().getString("voucherlistreport.period.date"),
                                    iFormat.format(SSDateUtil.toDate(iDateFrom)),
                                    iFormat.format(SSDateUtil.toDate(iDateTo))));
                            iPrinter.addParameter("periodText", " ");
                        }

                        if (iDialog.isNumberSelected()) {
                            Integer iNumberFrom = iDialog.getNumberFrom();
                            Integer iNumberTo = iDialog.getNumberTo();

                            iPrinter.addParameter("periodTitle",
                                    String.format(
                                    SSBundle.getBundle().getString(
                                            "voucherlistreport.period.number"),
                                            iNumberFrom,
                                            iNumberTo));
                            iPrinter.addParameter("periodText", " ");
                        }

                        iPrinter.preview(iMainFrame);

                    });

    }

    /**
     *
     * @param iMainFrame
     * @param pYearData
     */
    public static void MainbookReport(final SSMainFrame iMainFrame, final SSNewAccountingYear pYearData) {
        final SSMainBookDialog iDialog = new SSMainBookDialog(iMainFrame);

        iDialog.setLocalDateFrom(pYearData.getLocalFrom());
        iDialog.setLocalDateTo(pYearData.getLocalTo());

        iDialog.addOkActionListener(e -> {

                iDialog.closeDialog();

                final LocalDate  lDateFrom = iDialog.getLocalDateFrom();
                final LocalDate  lDateTo = iDialog.getLocalDateTo();
                final SSAccount  lAccountFrom = iDialog.getAccountFrom();
                final SSAccount  lAccountTo = iDialog.getAccountTo();

                final SSNewProject    iProject = iDialog.getProject();
                final SSNewResultUnit iResultUnit = iDialog.getResultUnit();
                final boolean      isProjectSelected = iDialog.isProjectSelected();
                final boolean      isResultUnitSelected = iDialog.isResultUnitSelected();

                SSProgressDialog.runProgress(iMainFrame,
                        () -> {

                                SSMainBookPrinter iPrinter = new SSMainBookPrinter(pYearData,
                                        lAccountFrom, lAccountTo, lDateFrom, lDateTo, iProject,
                                        iResultUnit);

                                if (isProjectSelected) {}
                                if (isResultUnitSelected) {}

                                iPrinter.preview(iMainFrame);

                            });


            });
        iDialog.addCancelActionListener(e -> iDialog.closeDialog());
        iDialog.pack();
        iDialog.setLocationRelativeTo(iMainFrame);
        iDialog.setVisible();

    }

    /**
     *
     * @param iMainFrame
     * @param bundle
     * @param yearData
     * @param lastYearData
     */
    public static void buildResultReport(final SSMainFrame iMainFrame, final ResourceBundle bundle, final SSNewAccountingYear yearData, final SSNewAccountingYear lastYearData) {
        LocalDate from = yearData.getLocalFrom();
        LocalDate to = yearData.getLocalTo();

        final SSDialog iDialog = new SSDialog(iMainFrame,
                bundle.getString("resultreport.perioddialog.title"));
        final SSResultPrinterSetupPanel iPanel = new SSResultPrinterSetupPanel();

        iPanel.setLocalFrom(from);
        iPanel.setLocalTo(to);
        iPanel.setPrintBudget(false);
        iPanel.setPrintLastyear(false);
        iPanel.setPrintLastyearEnabled(lastYearData != null);

        iDialog.add(iPanel.getPanel(), BorderLayout.CENTER);

        iPanel.addOkActionListener(e -> {

                final LocalDate lFrom = iPanel.getLocalFrom();
                final LocalDate lTo = iPanel.getLocalTo();
                final boolean lPrintBudget = iPanel.getPrintBudget();
                final boolean lPrintLastyear = iPanel.getPrintLastyear();

                iDialog.closeDialog();

                SSProgressDialog.runProgress(iMainFrame,
                        () -> {

                                SSResultPrinter iPrinter = new SSResultPrinter(lFrom, lTo,
                                        lPrintBudget, lPrintLastyear);

                                iPrinter.preview(iMainFrame);

                            });


            });
        iPanel.addCancelActionListener(e -> iDialog.closeDialog());

	iDialog.getRootPane().setDefaultButton(iPanel.getButtonPanel().getOkButton());

        iDialog.pack();
        iDialog.setLocationRelativeTo(iMainFrame);
        iDialog.setVisible();
    }

    public static void buildOwnReport(final SSMainFrame iMainFrame, final SSOwnReport iOwnReport) {
        SSPeriodSelectionDialog iDateDialog = new SSPeriodSelectionDialog(iMainFrame,
                "Välj period");
        SSNewAccountingYear iYear = se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentYear();

        iDateDialog.setLocalFrom(iYear.getLocalFrom());
        iDateDialog.setLocalTo(iYear.getLocalTo());
        iDateDialog.setLocationRelativeTo(iMainFrame);

        if (iDateDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final LocalDate iFrom = iDateDialog.getLocalFrom();
        final LocalDate iTo = iDateDialog.getLocalTo();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        SSOwnReportPrinter iPrinter = new SSOwnReportPrinter(iFrom, iTo,
                                iOwnReport);

                        iPrinter.preview(iMainFrame);

                    });

    }

    /**
     *
     * @param iMainFrame
     * @param bundle
     * @param iAccountingYear
     */
    public static void ProjectResultReport(final SSMainFrame iMainFrame, final ResourceBundle bundle, SSNewAccountingYear iAccountingYear) {
        final SSProjectResultSetupDialog iDialog = new SSProjectResultSetupDialog(
                iMainFrame, bundle.getString("resultreport.perioddialog.title"));

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final LocalDate iFrom = iDialog.getLocalFrom();
        final LocalDate iTo = iDialog.getLocalTo();
        final SSNewProject iProject = iDialog.getProject();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        SSProjectResultPrinter iPrinter = new SSProjectResultPrinter(iFrom, iTo,
                                iProject);

                        iPrinter.preview(iMainFrame);

                    });
    }

    /**
     *
     * @param iMainFrame
     * @param bundle
     * @param iAccountingYear
     */
    public static void ResultUnitResultReport(final SSMainFrame iMainFrame, final ResourceBundle bundle, SSNewAccountingYear iAccountingYear) {

        final SSResultUnitResultSetupDialog iDialog = new SSResultUnitResultSetupDialog(
                iMainFrame, bundle.getString("resultreport.perioddialog.title"));

        iDialog.setLocalFrom(iAccountingYear.getLocalFrom());
        iDialog.setLocalTo(iAccountingYear.getLocalTo());
        iDialog.setLocationRelativeTo(iMainFrame);
        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final LocalDate iFrom = iDialog.getLocalFrom();
        final LocalDate iTo = iDialog.getLocalTo();
        final SSNewResultUnit iResultUnit = iDialog.getSelectedResultUnit();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        SSResultUnitResultPrinter iPrinter = new SSResultUnitResultPrinter(iFrom,
                                iTo, iResultUnit);

                        iPrinter.preview(iMainFrame);

                    });

    }

    /**
     *
     * @param iMainFrame
     * @param bundle
     * @param iAccountingYear
     */
    public static void buildBalanceReport(final SSMainFrame iMainFrame, final ResourceBundle bundle, final SSNewAccountingYear iAccountingYear) {
        SSPeriodSelectionDialog iDialog = new SSPeriodSelectionDialog(iMainFrame,
                bundle.getString("balancereport.perioddialog.title"));

        iDialog.setLocalFrom(iAccountingYear.getLocalFrom());
        iDialog.setLocalTo(iAccountingYear.getLocalTo());
        iDialog.setLocationRelativeTo(iMainFrame);
        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final LocalDate iFrom = iDialog.getLocalFrom();
        final LocalDate iTo = iDialog.getLocalTo();

        SSProgressDialog.runProgress(iMainFrame, () -> {

                SSBalancePrinter iPrinter = new SSBalancePrinter(iFrom, iTo);

                iPrinter.preview(iMainFrame);

            });

    }

    /**
     *
     * @param iMainFrame
     * @param bundle
     * @param iAccountingYear
     */
    public static void buildBudgetReport(final SSMainFrame iMainFrame, final ResourceBundle bundle, final SSNewAccountingYear iAccountingYear) {
        SSPeriodSelectionDialog iDialog = new SSPeriodSelectionDialog(iMainFrame,
                bundle.getString("budgetreport.perioddialog.title"));

        iDialog.setLocalFrom(iAccountingYear.getLocalFrom());
        iDialog.setLocalTo(iAccountingYear.getLocalTo());
        iDialog.setLocationRelativeTo(iMainFrame);
        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final LocalDate iFrom = iDialog.getLocalFrom();
        final LocalDate iTo = iDialog.getLocalTo();

        SSProgressDialog.runProgress(iMainFrame, () -> {

                SSBudgetPrinter iPrinter = new SSBudgetPrinter(iFrom, iTo);

                iPrinter.preview(iMainFrame);

            });
    }

    /**
     *
     * @param iMainFrame
     * @param bundle
     * @param iAccountingYear
     */
    public static void VATReport2015(final SSMainFrame iMainFrame, final ResourceBundle bundle, final SSNewAccountingYear iAccountingYear) {
        final String lockString = "voucher"
                + se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany().getId()
                + se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentYear().getId();
        SSVATReportDialog iDialog = new SSVATReportDialog(iMainFrame);

        iDialog.setLocationRelativeTo(iMainFrame);
        int iResponce = iDialog.showDialog();

        if (iResponce != JOptionPane.OK_OPTION) {
            return;
        }

        final LocalDate iFrom = iDialog.getLocalFrom();
        final LocalDate iTo = iDialog.getLocalTo();

        // The voucher is dated on the last day of the period, which must be in the open accounting year
        if (iTo.isBefore(iAccountingYear.getLocalFrom()) || iTo.isAfter(iAccountingYear.getLocalTo())) {
            SSInformationDialog.showDialog(iMainFrame, "invoiceframe.voucher.badyear",
                    Integer.toString(iTo.getYear()));
            return;
        }

	final int iStartVoucher = iDialog.getStartVoucher();

        // Get the R1, R2 and A accounts
        final SSAccount iAccountR1 = iDialog.getAccountR1();
        final SSAccount iAccountR2 = iDialog.getAccountR2();
        final SSAccount iAccountA = iDialog.getAccountA();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        SSMultiPrinter iPrinter = new SSMultiPrinter();

                        SSVATReport2015Printer   iPrinter1 = new SSVATReport2015Printer(
                                iAccountingYear, iFrom, iTo,
                                iStartVoucher);
                        SSVATControl2015Printer  iPrinter2 = new SSVATControl2015Printer(
                                iAccountingYear, iFrom, iTo,
                                iStartVoucher);

                        final SSVoucher iVoucher = iPrinter2.getVoucher(iAccountR1, iAccountR2,
                                iAccountA);
                        iVoucher.setSeries(
                                SSAccountingContext.resolveVoucherSeriesForEventCode(
                                        SSAccountingContext.VOUCHER_EVENT_CODE_VAT_REPORT));
                        assignNextVoucherNumberForSeries(iVoucher);

                        SSVoucherPrinter  iPrinter3 = new SSVoucherPrinter(iVoucher,
                                bundle.getString("vatbasisreport.title"), iAccountR1, iAccountR2,
                                iAccountA);

                        iPrinter.addReport(iPrinter1);
                        iPrinter.addReport(iPrinter2);
                        iPrinter.addReport(iPrinter3);

                        iPrinter.preview(iMainFrame,
                                e -> {
                                        Optional<String> iVoucherError = findVatVoucherError(iVoucher);
                                        if (iVoucherError.isPresent()) {
                                            BigDecimal iDebetSum = SSVoucherMath.getDebetSum(iVoucher);
                                            BigDecimal iCreditSum = SSVoucherMath.getCreditSum(iVoucher);
                                            SSInformationDialog.showDialog(iMainFrame, iVoucherError.get(),
                                                    iDebetSum.setScale(2, RoundingMode.HALF_UP),
                                                    iCreditSum.setScale(2, RoundingMode.HALF_UP));
                                            return;
                                        }

                                        DateFormat iFormat = DateFormat.getDateInstance(DateFormat.SHORT);
                                        SSQueryDialog iDialog1 = new SSQueryDialog(iMainFrame,
                                                SSBundle.getBundle(), "vatcontrol2015.voucherdialog",
                                                iFormat.format(SSDateUtil.toDate(iFrom)),
                                                iFormat.format(SSDateUtil.toDate(iTo)),
                                                SSVoucherPrintReference.toDisplayString(iVoucher));

                                        int iResponce1 = iDialog1.getResponce();

                                        if (iResponce1 != JOptionPane.OK_OPTION) {
                                            return;
                                        }
                                        SSAccountingContext.addVoucher(iVoucher, true);

                                        if (SSVoucherFrame.getInstance() != null) {
                                            SSVoucherFrame.getInstance().getModel().fireTableDataChanged();
                                        }

                                    });

                    });
    }

    /**
     * Checks whether a VAT report voucher may be registered: debet and credit must be equal to two
     * decimals and the turnover must not be zero. Rows without an account are not included in the sums.
     *
     * @param pVoucher the VAT report voucher
     * @return the bundle key prefix of the error dialog, or empty if the voucher may be registered
     */
    static Optional<String> findVatVoucherError(SSVoucher pVoucher) {
        if (SSVoucherMath.getRoundedDebetMinusCreditSum(pVoucher).signum() != 0) {
            return Optional.of("vatcontrol2015.voucherdialog.notbalanced");
        }
        if (SSVoucherMath.getDebetSum(pVoucher).setScale(2, RoundingMode.HALF_UP).signum() == 0) {
            return Optional.of("vatcontrol2015.voucherdialog.zero");
        }
        return Optional.empty();
    }

    /**
     *
     * @param iMainFrame
     */
    public static void SimplestatementReport(final SSMainFrame iMainFrame) {
        SSPeriodSelectionDialog iDialog = new SSPeriodSelectionDialog(iMainFrame,
                SSBundle.getBundle().getString("simplestatement.dialog.title"));

        iDialog.setLocalFrom(se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentYear().getLocalFrom());
        iDialog.setLocalTo(se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentYear().getLocalTo());
        iDialog.setLocationRelativeTo(iMainFrame);
        if (iDialog.showDialog() != JOptionPane.YES_NO_OPTION) {
            return;
        }

        final LocalDate iFrom = iDialog.getLocalFrom();
        final LocalDate iTo = iDialog.getLocalTo();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        SSSimpleStatementPrinter iPrinter = new SSSimpleStatementPrinter(iFrom,
                                iTo);

                        iPrinter.preview(iMainFrame);

                    });
    }

    /**
     *
     * @param iMainFrame
     * @param pVoucher
     * @param pAccountingYear
     * @param pFrom
     * @param pTo
     */
    public static void dialogVATVoucher(final SSMainFrame iMainFrame, final SSVoucher pVoucher,
            final SSNewAccountingYear pAccountingYear, final LocalDate pFrom, final LocalDate pTo) {
        DateFormat format = DateFormat.getDateInstance(DateFormat.SHORT);

        // Manually construct an input popup
        SSQueryDialog iDialog = new SSQueryDialog(iMainFrame, SSBundle.getBundle(),
                "vatbasis.dialog", format.format(SSDateUtil.toDate(pFrom)),
                format.format(SSDateUtil.toDate(pTo)),
                pVoucher.getNumber());
        int iResponce = iDialog.getResponce();

        if (iResponce != JOptionPane.YES_NO_OPTION) {
            return;
        }
        se.swedsoft.bookkeeping.data.system.SSAccountingContext.addVoucher(pVoucher, false);

        if (SSVoucherFrame.getInstance() != null) {
            SSVoucherFrame.getInstance().getModel().fireTableDataChanged();
        }
    }

    /**
     *
     * @param iMainFrame
     * @param bundle
     * @param yearData
     */
    public static void buildAccountDiagramReport(final SSMainFrame iMainFrame, final ResourceBundle bundle, final SSNewAccountingYear yearData) {
        List<SSAccount> iAccounts = se.swedsoft.bookkeeping.data.system.SSAccountingContext.getAccounts();

        List<SSAccount> iAccountsWithoutSRUCode = SSAccountMath.getAccountsWithoutSRUCode(
                iAccounts);

        if (!iAccountsWithoutSRUCode.isEmpty()) {
            new SSWarningDialog(iMainFrame, "accountdiagramreport.dialogmissingSRUCode");
        }

        SSProgressDialog.runProgress(iMainFrame, () -> {

                SSAccountdiagramPrinter iPrinter = new SSAccountdiagramPrinter();

                iPrinter.preview(iMainFrame);

            });

    }

    /**
     *
     * @param iMainFrame
     */
    public static void OrderListReport(final SSMainFrame iMainFrame) {
        SSOrderListDialog iDialog = new SSOrderListDialog(iMainFrame);

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final List<SSOrder> iOrders = iDialog.getOrdersToPrint();

        SSProgressDialog.runProgress(iMainFrame, () -> {

                SSOrderListPrinter iPrinter = new SSOrderListPrinter(iOrders);

                iPrinter.preview(iMainFrame);

            });
    }

    /**
     *
     * @param iMainFrame
     */
    public static void InvoiceListReport(final SSMainFrame iMainFrame) {
        SSInvoiceListDialog iDialog = new SSInvoiceListDialog(iMainFrame);

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final List<SSInvoice> iInvoices = iDialog.getInvoicesToPrint();

        SSProgressDialog.runProgress(iMainFrame, () -> {

                SSInvoiceListPrinter iPrinter = new SSInvoiceListPrinter(iInvoices);

                iPrinter.preview(iMainFrame);

            });
    }

    /**
     *
     * @param iMainFrame
     */
    public static void CreditInvoiceListReport(final SSMainFrame iMainFrame) {
        SSCreditInvoiceListDialog iDialog = new SSCreditInvoiceListDialog(iMainFrame);

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final List<SSCreditInvoice> iInvoices = iDialog.getInvoicesToPrint();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        SSCreditInvoiceListPrinter iPrinter = new SSCreditInvoiceListPrinter(
                                iInvoices);

                        iPrinter.preview(iMainFrame);

                    });
    }

    /**
     *
     * @param iMainFrame
     */
    public static void TenderListReport(final SSMainFrame iMainFrame) {
        SSTenderListDialog iDialog = new SSTenderListDialog(iMainFrame);

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final List<SSTender> iTenders = iDialog.getTendersToPrint();

        SSProgressDialog.runProgress(iMainFrame, () -> {

                SSTenderListPrinter iPrinter = new SSTenderListPrinter(iTenders);

                iPrinter.preview(iMainFrame);

            });
    }

    /**
     *
     * @param iMainFrame
     */
    public static void PurchaseOrderListReport(final SSMainFrame iMainFrame) {
        SSPurchaseOrderListDialog iDialog = new SSPurchaseOrderListDialog(iMainFrame);

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final List<SSPurchaseOrder> iOrders = iDialog.getElementsToPrint();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        SSPurchaseOrderListPrinter iPrinter = new SSPurchaseOrderListPrinter(
                                iOrders);

                        iPrinter.preview(iMainFrame);

                    });
    }

    /**
     *
     * @param iMainFrame
     */
    public static void SupplierInvoiceListReport(final SSMainFrame iMainFrame) {
        SSSupplierInvoiceListDialog iDialog = new SSSupplierInvoiceListDialog(iMainFrame);

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final List<SSSupplierInvoice> iInvoices = iDialog.getElementsToPrint();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        SSSupplierInvoiceListPrinter iPrinter = new SSSupplierInvoiceListPrinter(
                                iInvoices);

                        iPrinter.preview(iMainFrame);

                    });
    }

    /**
     *
     * @param iMainFrame
     */
    public static void SupplierCreditInvoiceListReport(final SSMainFrame iMainFrame) {
        SSSupplierCreditInvoiceListDialog iDialog = new SSSupplierCreditInvoiceListDialog(
                iMainFrame);

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final List<SSSupplierCreditInvoice> iInvoices = iDialog.getElementsToPrint();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        SSSupplierCreditInvoiceListPrinter iPrinter = new SSSupplierCreditInvoiceListPrinter(
                                iInvoices);

                        iPrinter.preview(iMainFrame);

                    });
    }

    /**
     *
     * @param iMainFrame
     */
    public static void InventoryList(final SSMainFrame iMainFrame) {
        final SSInventoryListDialog iDialog = new SSInventoryListDialog(iMainFrame);

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }
        final List<SSInventory> iInventories = iDialog.getElementsToPrint();
        final boolean           isDateSelected = iDialog.isDateSelected();
        final boolean           isProductSelected = iDialog.isProductSelected();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        SSInventoryListPrinter iPrinter = new SSInventoryListPrinter(iInventories);

                        if (isDateSelected) {
                            iPrinter.addParameter("dateFrom", SSDateUtil.toDate(iDialog.getLocalDateFrom()));
                            iPrinter.addParameter("dateTo", SSDateUtil.toDate(iDialog.getLocalDateTo()));
                        }
                        if (isProductSelected) {
                            SSProduct iProduct = iDialog.getProduct();

                            iPrinter.addParameter("periodTitle",
                                    SSBundle.getBundle().getString(
                                    "inventorylistreport.producttitle"));
                            iPrinter.addParameter("periodText",
                                    iProduct == null ? null : iProduct.getNumber());
                        }

                        iPrinter.preview(iMainFrame);

                    });
    }

    /**
     *
     * @param iMainFrame
     */
    public static void IndeliveryList(final SSMainFrame iMainFrame) {
        final SSIndeliveryListDialog iDialog = new SSIndeliveryListDialog(iMainFrame);

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }
        final List<SSIndelivery> iIndeliveries = iDialog.getElementsToPrint();
        final boolean            isDateSelected = iDialog.isDateSelected();
        final boolean            isProductSelected = iDialog.isProductSelected();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        SSIndeliveryListPrinter iPrinter = new SSIndeliveryListPrinter(
                                iIndeliveries);

                        if (isDateSelected) {
                            iPrinter.addParameter("dateFrom", SSDateUtil.toDate(iDialog.getLocalDateFrom()));
                            iPrinter.addParameter("dateTo", SSDateUtil.toDate(iDialog.getLocalDateTo()));
                        }
                        if (isProductSelected) {
                            SSProduct iProduct = iDialog.getProduct();

                            iPrinter.addParameter("periodTitle",
                                    SSBundle.getBundle().getString(
                                    "indeliverylistreport.producttitle"));
                            iPrinter.addParameter("periodText",
                                    iProduct == null ? null : iProduct.getNumber());
                        }
                        iPrinter.preview(iMainFrame);

                    });
    }

    /**
     *
     * @param iMainFrame
     */
    public static void OutdeliveryList(final SSMainFrame iMainFrame) {
        final SSOutdeliveryListDialog iDialog = new SSOutdeliveryListDialog(iMainFrame);

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }
        final List<SSOutdelivery> iOutdeliveries = iDialog.getElementsToPrint();
        final boolean             isDateSelected = iDialog.isDateSelected();
        final boolean             isProductSelected = iDialog.isProductSelected();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        SSOutdeliveryListPrinter iPrinter = new SSOutdeliveryListPrinter(
                                iOutdeliveries);

                        if (isDateSelected) {
                            LocalDate iDateFrom = iDialog.getLocalDateFrom();
                            LocalDate iDateTo = iDialog.getLocalDateTo();

                            iPrinter.addParameter("dateFrom", SSDateUtil.toDate(iDateFrom));
                            iPrinter.addParameter("dateTo", SSDateUtil.toDate(iDateTo));
                        }
                        if (isProductSelected) {
                            SSProduct iProduct = iDialog.getProduct();

                            iPrinter.addParameter("periodTitle",
                                    SSBundle.getBundle().getString(
                                    "indeliverylistreport.producttitle"));
                            iPrinter.addParameter("periodText",
                                    iProduct == null ? null : iProduct.getNumber());
                        }
                        iPrinter.preview(iMainFrame);

                    });
    }

    /**
     *
     * @param iMainFrame
     */
    public static void InpaymentList(final SSMainFrame iMainFrame) {
        final SSInpaymentListDialog iDialog = new SSInpaymentListDialog(iMainFrame);

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final List<SSInpayment> iInpayments = iDialog.getElementsToPrint();
        final boolean           isDateSelected = iDialog.isDateSelected();
        final boolean           isCustomerSelected = iDialog.isCustomerSelected();
        final boolean           isInvoiceSelected = iDialog.isInvoiceSelected();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        SSInpaymentListPrinter iPrinter = new SSInpaymentListPrinter(iInpayments);

                        if (isDateSelected) {
                            LocalDate iDateFrom = iDialog.getLocalDateFrom();
                            LocalDate iDateTo = iDialog.getLocalDateTo();

                            iPrinter.addParameter("dateFrom", SSDateUtil.toDate(iDateFrom));
                            iPrinter.addParameter("dateTo", SSDateUtil.toDate(iDateTo));
                        }
                        if (isCustomerSelected) {
                            SSCustomer iCustomer = iDialog.getCustomer();

                            iPrinter.addParameter("periodTitle",
                                    SSBundle.getBundle().getString(
                                    "inpaymentlistreport.customertitle"));
                            iPrinter.addParameter("periodText",
                                    iCustomer == null ? null : iCustomer.getNumber() + " " + iCustomer.getName());
                        }
                        if (isInvoiceSelected) {
                            SSInvoice iInvoice = iDialog.getInvoice();

                            iPrinter.addParameter("periodTitle",
                                    SSBundle.getBundle().getString(
                                    "inpaymentlistreport.invoicetitle"));
                            iPrinter.addParameter("periodText",
                                    iInvoice == null ? null : iInvoice.getNumber().toString());
                        }

                        iPrinter.preview(iMainFrame);

                    });
    }

    /**
     *
     * @param iMainFrame
     */
    public static void OutpaymentList(final SSMainFrame iMainFrame) {
        final SSOutpaymentListDialog iDialog = new SSOutpaymentListDialog(iMainFrame);

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final List<SSOutpayment> iInpayments = iDialog.getElementsToPrint();
        final boolean           isDateSelected = iDialog.isDateSelected();
        final boolean           isSupplierSelected = iDialog.isSupplierSelected();
        final boolean           isInvoiceSelected = iDialog.isInvoiceSelected();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        SSOutpaymentListPrinter iPrinter = new SSOutpaymentListPrinter(iInpayments);

                        if (isDateSelected) {
                            iPrinter.addParameter("dateFrom", SSDateUtil.toDate(iDialog.getLocalDateFrom()));
                            iPrinter.addParameter("dateTo", SSDateUtil.toDate(iDialog.getLocalDateTo()));
                        }
                        if (isSupplierSelected) {
                            SSSupplier iSupplier = iDialog.getSupplier();

                            iPrinter.addParameter("periodTitle",
                                    SSBundle.getBundle().getString(
                                    "outpaymentlistreport.suppliertitle"));
                            iPrinter.addParameter("periodText",
                                    iSupplier == null ? null : iSupplier.getNumber() + " " + iSupplier.getName());
                        }
                        if (isInvoiceSelected) {
                            SSSupplierInvoice iInvoice = iDialog.getInvoice();

                            iPrinter.addParameter("periodTitle",
                                    SSBundle.getBundle().getString(
                                    "outpaymentlistreport.invoicetitle"));
                            iPrinter.addParameter("periodText",
                                    iInvoice == null ? null : iInvoice.getNumber().toString());
                        }

                        iPrinter.preview(iMainFrame);

                    });
    }

    /**
     *
     * @param iMainFrame
     */
    public static void StockValue(final SSMainFrame iMainFrame) {
        SSStockValueDialog iDialog = new SSStockValueDialog(iMainFrame);

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final LocalDate iDate = iDialog.getLocalDate();
        final boolean isDateSelected = iDialog.isDateSelected();

        SSProgressDialog.runProgress(iMainFrame, () -> {

                SSStockValuePrinter iPrinter;

                if (isDateSelected) {
                    iPrinter = new SSStockValuePrinter(iDate);
                } else {
                    iPrinter = new SSStockValuePrinter();
                }

                if (isDateSelected) {}

                iPrinter.preview(iMainFrame);

            });
    }

    /**
     *
     * @param iMainFrame
     */
    public static void StockAccount(final SSMainFrame iMainFrame) {

        SSStockAccountDialog iDialog = new SSStockAccountDialog(iMainFrame);

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }
        final LocalDate iDate = iDialog.getLocalDate();
        final boolean iDateSelected = iDialog.isDateSelected();

        SSProgressDialog.runProgress(iMainFrame, () -> {


                SSStockAccountPrinter iPrinter;

                if (iDateSelected) {
                    iPrinter = new SSStockAccountPrinter(iDate);
                } else {
                    iPrinter = new SSStockAccountPrinter();
                }
                iPrinter.preview(iMainFrame);

            });
    }

    /**
     *
     * @param iMainFrame
     */
    public static void AccountsRecievableReport(final SSMainFrame iMainFrame) {
        SSAccountsrecievableDialog iDialog = new SSAccountsrecievableDialog(iMainFrame);

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }
        final LocalDate iDate = iDialog.getLocalDate();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        SSAccountsRecievablePrinter iPrinter = new SSAccountsRecievablePrinter(
                                iDate);

                        iPrinter.preview(iMainFrame);

                    });

    }

    /**
     *
     * @param iMainFrame
     */
    public static void CustomerClaimReport(final SSMainFrame iMainFrame) {
        SSCustomerclaimDialog iDialog = new SSCustomerclaimDialog(iMainFrame);

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final LocalDate iDate = iDialog.getLocalDate();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        SSCustomerclaimPrinter iPrinter = new SSCustomerclaimPrinter(iDate);

                        iPrinter.preview(iMainFrame);

                    });

    }

    /**
     *
     * @param iMainFrame
     */
    public static void AccountsPayableReport(final SSMainFrame iMainFrame) {
        SSAccountsPayableDialog iDialog = new SSAccountsPayableDialog(iMainFrame);

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final LocalDate iDate = iDialog.getLocalDate();

        SSProgressDialog.runProgress(iMainFrame, () -> {

                SSAccountsPayablePrinter iPrinter = new SSAccountsPayablePrinter(iDate);

                iPrinter.preview(iMainFrame);

            });

    }

    /**
     *
     * @param iMainFrame
     */
    public static void SupplierDebtReport(final SSMainFrame iMainFrame) {
        SSSupplierdebtDialog iDialog = new SSSupplierdebtDialog(iMainFrame);

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }
        final LocalDate iDate = iDialog.getLocalDate();

        SSProgressDialog.runProgress(iMainFrame, () -> {

                SSSupplierdebtPrinter iPrinter = new SSSupplierdebtPrinter(iDate);

                iPrinter.preview(iMainFrame);

            });

    }

    /**
     * Försäljningsrapport
     *
     * @param iMainFrame
     */
    public static void SaleReport(final SSMainFrame iMainFrame) {
        SSSaleReportDialog iDialog = new SSSaleReportDialog(iMainFrame);

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }
        final LocalDate                       iFrom = iDialog.getLocalFrom();
        final LocalDate                       iTo = iDialog.getLocalTo();
        final SSSaleReportPrinter.SortingMode iSortingMode = iDialog.getSortingMode();
        final boolean                         iAscending = iDialog.getAscending();

        SSProgressDialog.runProgress(iMainFrame,
                SSBundle.getBundle().getString("salereport.title"),
                () -> {

                        SSSaleReportPrinter iPrinter = new SSSaleReportPrinter(
                                iFrom, iTo, iSortingMode,
                                iAscending);

                        iPrinter.preview(iMainFrame);

                    });
    }

    /**
     *
     * @param iMainFrame
     * @param bundle
     * @param iAccountingYear
     */
    public static void Salevalues(final SSMainFrame iMainFrame, final ResourceBundle bundle, final SSNewAccountingYear iAccountingYear) {
        SSPeriodSelectionDialog iDialog = new SSPeriodSelectionDialog(iMainFrame,
                bundle.getString("salevalues.perioddialog.title"));

        if (iAccountingYear != null) {
            iDialog.setLocalFrom(iAccountingYear.getLocalFrom());
            iDialog.setLocalTo(iAccountingYear.getLocalTo());
        } else {
            LocalDate now = LocalDate.now();
            iDialog.setLocalFrom(now);
            iDialog.setLocalTo(now.plusMonths(1));
        }
        iDialog.setLocationRelativeTo(iMainFrame);
        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final LocalDate iFrom = iDialog.getLocalFrom();
        final LocalDate iTo = iDialog.getLocalTo();

        SSProgressDialog.runProgress(iMainFrame, () -> {

                SSSalevaluesPrinter iPrinter = new SSSalevaluesPrinter(iFrom, iTo);

                iPrinter.preview(iMainFrame);

            });
    }

    /**
     *
     * @param iMainFrame
     * @param bundle
     * @param iAccountingYear
     */
    public static void Purchasevalues(final SSMainFrame iMainFrame, final ResourceBundle bundle, final SSNewAccountingYear iAccountingYear) {
        SSPeriodSelectionDialog iDialog = new SSPeriodSelectionDialog(iMainFrame,
                bundle.getString("purchasevalues.perioddialog.title"));

        if (iAccountingYear != null) {
            iDialog.setLocalFrom(iAccountingYear.getLocalFrom());
            iDialog.setLocalTo(iAccountingYear.getLocalTo());
        } else {
            LocalDate now = LocalDate.now();
            iDialog.setLocalFrom(now);
            iDialog.setLocalTo(now.plusMonths(1));
        }
        iDialog.setLocationRelativeTo(iMainFrame);
        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final LocalDate iFrom = iDialog.getLocalFrom();
        final LocalDate iTo = iDialog.getLocalTo();

        SSProgressDialog.runProgress(iMainFrame, () -> {

                SSPurchasevaluePrinter iPrinter = new SSPurchasevaluePrinter(iFrom, iTo);

                iPrinter.preview(iMainFrame);

            });
    }

    /**
     *
     * @param iMainFrame
     * @param iInvoices
     */
    public static void InvoiceReport(final SSMainFrame iMainFrame, final List<SSInvoice> iInvoices) {
        final List<SSInvoice> iAllowedInvoices = iInvoices.stream()
                .filter(SSInvoiceActionPolicy::canPrint)
                .collect(Collectors.toList());
        if (iAllowedInvoices.isEmpty()) {
            return;
        }

        SSLanguageDialog iDialog = new SSLanguageDialog(iMainFrame,
                SSBundle.getBundle().getString("report.title.invoice"));

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final Locale iLanguage = iDialog.getLanguage();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        SSMultiPrinter iPrinter = new SSMultiPrinter();

                        for (SSInvoice iInvoice : iAllowedInvoices) {
                            SSInvoicePrinter iInvoicePrinter = new SSInvoicePrinter(iInvoice,
                                    iLanguage);

                            iPrinter.addReport(iInvoicePrinter);
                        }
                        Runnable iEmailAction = null;
                        if (iAllowedInvoices.size() == 1) {
                            SSInvoice iSingleInvoice = iAllowedInvoices.get(0);
                            iEmailAction = () -> {
                                if (!SSMail.isOk(iSingleInvoice.getCustomer())) {
                                    return;
                                }
                                if (sendInvoiceByEmail(iSingleInvoice, iLanguage)) {
                                    markInvoicesAsPrinted(Collections.singletonList(iSingleInvoice));
                                }
                            };
                        }

                        iPrinter.preview(iMainFrame, () -> markInvoicesAsPrinted(iAllowedInvoices), iEmailAction,
                                true);


                    });
    }

    public static void EmailInvoiceReport(final SSMainFrame iMainFrame, final SSInvoice iInvoice) {
        if (!SSInvoiceActionPolicy.canSendByEmail(iInvoice)) {
            return;
        }

        SSLanguageDialog iDialog = new SSLanguageDialog(iMainFrame,
                SSBundle.getBundle().getString("report.title.invoice"));

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final Locale iLanguage = iDialog.getLanguage();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {
                        if (sendInvoiceByEmail(iInvoice, iLanguage)) {
                            markInvoicesAsPrinted(Collections.singletonList(iInvoice));
                        }
                    });
    }

    /**
     *
     * @param iMainFrame
     * @param iInvoices
     */
    public static void OCRInvoiceReport(final SSMainFrame iMainFrame, final List<SSInvoice> iInvoices) {
        final List<SSInvoice> iAllowedInvoices = iInvoices.stream()
                .filter(SSInvoiceActionPolicy::canPrint)
                .collect(Collectors.toList());
        if (iAllowedInvoices.isEmpty()) {
            return;
        }

        String iBankGiroNumber = se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany().getBankGiroNumber();
        if (iBankGiroNumber == null || iBankGiroNumber.trim().isEmpty()) {
            new SSInformationDialog(iMainFrame, "ocrinvoice.dialog.nobankgiro");
            return;
        }

        SSOCRInvoiceDialog iDialog = new SSOCRInvoiceDialog(iMainFrame,
                SSBundle.getBundle().getString("report.title.ocrinvoice"));

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final Locale  iLanguage = iDialog.getLanguage();
        final boolean iShowBackground = iDialog.doShowBackground();

        for (SSInvoice iInvoice : iAllowedInvoices) {
            String iOCRNumber = SSOCRNumber.getOCRNumber(iInvoice);

            iInvoice.setOCRNumber(iOCRNumber);
            se.swedsoft.bookkeeping.data.system.SSSalesContext.updateInvoice(iInvoice);
        }

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        SSMultiPrinter iPrinter = new SSMultiPrinter();

                        for (SSInvoice iInvoice : iAllowedInvoices) {
                            SSOCRInvoicePrinter iInvoicePrinter = new SSOCRInvoicePrinter(iInvoice,
                                    iLanguage, iShowBackground);

                            iPrinter.addReport(iInvoicePrinter);
                        }
                        iPrinter.preview(iMainFrame, () -> markInvoicesAsPrinted(iAllowedInvoices));

                    });
    }

    private static void markInvoicesAsPrinted(List<SSInvoice> iInvoices) {
        for (SSInvoice iInvoice : iInvoices) {
            if (!iInvoice.isPrinted()) {
                iInvoice.setPrinted();
                se.swedsoft.bookkeeping.data.system.SSSalesContext.updateInvoice(iInvoice);
            }
        }
    }

    private static boolean sendInvoiceByEmail(SSInvoice iInvoice, Locale iLanguage) {
        SSMultiPrinter iPrinter = new SSMultiPrinter();
        SSInvoicePrinter iInvoicePrinter = new SSInvoicePrinter(iInvoice, iLanguage);

        iPrinter.addReport(iInvoicePrinter);
        iPrinter.generateReport();
        iPrinter.getPrinter();

        String iFileName = iPrinter.getFileName() + ".pdf";
        if (!PDF_FILE_DIR.exists()) {
            PDF_FILE_DIR.mkdirs();
        }

        try {
            JasperExportManager.exportReportToPdfFile(iPrinter.getPrinter(),
                    new File(PDF_FILE_DIR, iFileName).getPath());
        } catch (JRException e) {
            LOG.error("Unexpected error", e);
        }

        String iSubject = "Faktura " + iInvoice.getNumber() + " från "
                + se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany().getName();

        try {
            if (!SSMail.sendMail(iInvoice.getCustomer().getEMail(), iSubject, iFileName)) {
                return false;
            }
        } catch (MessagingException e) {
            LOG.error("Unexpected error", e);
            new SSErrorDialog(SSMainFrame.getInstance(), "mail.somethingwrong");
            return false;
        }
        SSInformationDialog.showDialog(SSMainFrame.getInstance(), "mail.success");
        return true;
    }

    /**
     *
     * @param iMainFrame
     * @param iCreditInvoices
     */
    public static void CreditInvoiceReport(final SSMainFrame iMainFrame, final List<SSCreditInvoice> iCreditInvoices) {
        final List<SSCreditInvoice> iAllowedCreditInvoices = iCreditInvoices.stream()
                .filter(SSInvoiceActionPolicy::canPrint)
                .collect(Collectors.toList());
        if (iAllowedCreditInvoices.isEmpty()) {
            return;
        }

        SSLanguageDialog iDialog = new SSLanguageDialog(iMainFrame,
                SSBundle.getBundle().getString("report.title.creditinvoice"));

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final Locale iLanguage = iDialog.getLanguage();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        SSMultiPrinter iPrinter = new SSMultiPrinter();

                        for (SSCreditInvoice iCreditInvoice : iAllowedCreditInvoices) {
                            SSCreditinvoicePrinter iCreditinvoicePrinter = new SSCreditinvoicePrinter(
                                    iCreditInvoice, iLanguage);

                            iPrinter.addReport(iCreditinvoicePrinter);
                        }
                        Runnable iEmailAction = null;
                        if (iAllowedCreditInvoices.size() == 1) {
                            SSCreditInvoice iSingleCreditInvoice = iAllowedCreditInvoices.get(0);
                            iEmailAction = () -> {
                                if (!SSMail.isOk(iSingleCreditInvoice.getCustomer())) {
                                    return;
                                }
                                if (sendCreditInvoiceByEmail(iSingleCreditInvoice, iLanguage)) {
                                    markCreditInvoicesAsPrinted(Collections.singletonList(iSingleCreditInvoice));
                                }
                            };
                        }

                        iPrinter.preview(iMainFrame, () -> markCreditInvoicesAsPrinted(iAllowedCreditInvoices), iEmailAction,
                                true);


                    });
    }

    public static void EmailCreditInvoiceReport(final SSMainFrame iMainFrame, final SSCreditInvoice iCreditInvoice) {
        if (!SSInvoiceActionPolicy.canSendByEmail(iCreditInvoice)) {
            return;
        }

        SSLanguageDialog iDialog = new SSLanguageDialog(iMainFrame,
                SSBundle.getBundle().getString("report.title.creditinvoice"));

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final Locale iLanguage = iDialog.getLanguage();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        if (sendCreditInvoiceByEmail(iCreditInvoice, iLanguage)) {
                            markCreditInvoicesAsPrinted(Collections.singletonList(iCreditInvoice));
                        }

                    });
    }

    private static void markCreditInvoicesAsPrinted(List<SSCreditInvoice> iCreditInvoices) {
        for (SSCreditInvoice iCreditInvoice : iCreditInvoices) {
            if (!iCreditInvoice.isPrinted()) {
                iCreditInvoice.setPrinted();
                se.swedsoft.bookkeeping.data.system.SSSalesContext.updateCreditInvoice(iCreditInvoice);
            }
        }
    }

    private static boolean sendCreditInvoiceByEmail(SSCreditInvoice iCreditInvoice, Locale iLanguage) {
        SSMultiPrinter iPrinter = new SSMultiPrinter();
        SSCreditinvoicePrinter iCreditInvoicePrinter = new SSCreditinvoicePrinter(iCreditInvoice, iLanguage);

        iPrinter.addReport(iCreditInvoicePrinter);

        iPrinter.generateReport();
        iPrinter.getPrinter();
        String iFileName = iPrinter.getFileName() + ".pdf";
        if (!PDF_FILE_DIR.exists()) {
            PDF_FILE_DIR.mkdirs();
        }
        try {
            JasperExportManager.exportReportToPdfFile(iPrinter.getPrinter(),
                    new File(PDF_FILE_DIR, iFileName).getPath());
        } catch (JRException e) {
            LOG.error("Unexpected error", e);
        }
        String iSubject = "Kreditfaktura " + iCreditInvoice.getNumber()
                + " från " + se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany().getName();

        try {
            if (!SSMail.sendMail(iCreditInvoice.getCustomer().getEMail(), iSubject, iFileName)) {
                return false;
            }
        } catch (MessagingException e) {
            LOG.error("Unexpected error", e);
            new SSErrorDialog(SSMainFrame.getInstance(), "mail.somethingwrong");
            return false;
        }
        SSInformationDialog.showDialog(SSMainFrame.getInstance(), "mail.success");
        return true;
    }

    /**
     *
     * @param iMainFrame
     * @param iOrders
     */
    public static void OrderReport(final SSMainFrame iMainFrame, final List<SSOrder> iOrders) {
        SSLanguageDialog iDialog = new SSLanguageDialog(iMainFrame,
                SSBundle.getBundle().getString("report.title.order"));

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final Locale iLanguage = iDialog.getLanguage();

        SSProgressDialog.runProgress(iMainFrame, () -> {

                SSMultiPrinter iPrinter = new SSMultiPrinter();

                for (SSOrder iOrder : iOrders) {
                    SSOrderPrinter iOrderPrinter = new SSOrderPrinter(iOrder, iLanguage);

                    iPrinter.addReport(iOrderPrinter);
                }
                iPrinter.preview(iMainFrame, () -> markOrdersAsPrinted(iOrders));

            });
    }

    /**
     * Marks the orders as printed and refreshes the order frame. Each order is read again before it is
     * saved, so that changes made while the preview was open are not overwritten.
     *
     * @param iOrders the orders that were printed, saved from the preview or sent by e-mail
     */
    private static void markOrdersAsPrinted(List<SSOrder> iOrders) {
        for (SSOrder iOrder : iOrders) {
            se.swedsoft.bookkeeping.data.system.SSSalesContext.getOrder(iOrder)
                    .filter(iCurrent -> !iCurrent.isPrinted())
                    .ifPresent(iCurrent -> {
                        iCurrent.setPrinted();
                        se.swedsoft.bookkeeping.data.system.SSSalesContext.updateOrder(iCurrent);
                    });
        }
        SSOrderFrame.fireTableDataChanged();
    }

    /**
     *
     * @param iMainFrame
     * @param iOrder
     */
    public static void EmailOrderReport(final SSMainFrame iMainFrame, final SSOrder iOrder) {
        SSLanguageDialog iDialog = new SSLanguageDialog(iMainFrame,
                SSBundle.getBundle().getString("report.title.order"));

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final Locale iLanguage = iDialog.getLanguage();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                                      SSMultiPrinter iPrinter = new SSMultiPrinter();
                                      SSOrderPrinter iOrderPrinter = new SSOrderPrinter(iOrder, iLanguage);

                                      iPrinter.addReport(iOrderPrinter);

                                      iPrinter.generateReport();
                                      iPrinter.getPrinter();
                                      String iFileName = "order.pdf";
                        if (!PDF_FILE_DIR.exists()) {
                            PDF_FILE_DIR.mkdirs();
                        }

                                      try {
                                          JasperExportManager.exportReportToPdfFile(iPrinter.getPrinter(),
                                                  new File(PDF_FILE_DIR, iFileName).getPath());
                                      } catch (JRException e) {
                                          LOG.error("Unexpected error", e);
                                      }
                                      String iSubject = "Order " + iOrder.getNumber() + " från "
                                              + se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany().getName();

                                      try {
                                          if (iOrder.getCustomer() != null) {
                                              if (!SSMail.sendMail(iOrder.getCustomer().getEMail(), iSubject,
                                                      iFileName)) {
                                                  return;
                                              }
                                              SwingUtilities.invokeLater(
                                                      () -> markOrdersAsPrinted(Collections.singletonList(iOrder)));
                                          }
                                      } catch (MessagingException e) {
                                          LOG.error("Unexpected error", e);
                                          new SSErrorDialog(SSMainFrame.getInstance(), "mail.somethingwrong");
                                          return;
                                      }
                                      SSInformationDialog.showDialog(SSMainFrame.getInstance(), "mail.success");

                    });
    }

    /**
     *
     * @param iMainFrame
     * @param iTenders
     */
    public static void TenderReport(final SSMainFrame iMainFrame, final List<SSTender> iTenders) {
        SSLanguageDialog iDialog = new SSLanguageDialog(iMainFrame,
                SSBundle.getBundle().getString("report.title.tender"));

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final Locale iLanguage = iDialog.getLanguage();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        SSMultiPrinter iPrinter = new SSMultiPrinter();

                        for (SSTender iTender : iTenders) {
                            SSTenderPrinter iTenderPrinter = new SSTenderPrinter(iTender,
                                    iLanguage);

                            iPrinter.addReport(iTenderPrinter);
                        }
                        iPrinter.preview(iMainFrame, () -> markTendersAsPrinted(iTenders));

                    });
    }

    /**
     * Marks the tenders as printed and refreshes the tender frame. Each tender is read again before it is
     * saved, so that changes made while the preview was open are not overwritten.
     *
     * @param iTenders the tenders that were printed, saved from the preview or sent by e-mail
     */
    private static void markTendersAsPrinted(List<SSTender> iTenders) {
        for (SSTender iTender : iTenders) {
            Repositories.tenders().findByTender(iTender)
                    .filter(iCurrent -> !iCurrent.isPrinted())
                    .ifPresent(iCurrent -> {
                        iCurrent.setPrinted();
                        Repositories.tenders().update(iCurrent);
                    });
        }
        SSTenderFrame.fireTableDataChanged();
    }

    /**
     *
     * @param iMainFrame
     * @param iTender
     */
    public static void EmailTenderReport(final SSMainFrame iMainFrame, final SSTender iTender) {
        SSLanguageDialog iDialog = new SSLanguageDialog(iMainFrame,
                SSBundle.getBundle().getString("report.title.tender"));

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final Locale iLanguage = iDialog.getLanguage();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                                      SSMultiPrinter iPrinter = new SSMultiPrinter();
                                      SSTenderPrinter iTenderPrinter = new SSTenderPrinter(iTender, iLanguage);

                                      iPrinter.addReport(iTenderPrinter);

                                      iPrinter.generateReport();
                                      iPrinter.getPrinter();
                                      String iFileName = "offert.pdf";
                        if (!PDF_FILE_DIR.exists()) {
                            PDF_FILE_DIR.mkdirs();
                        }

                                      try {
                                          JasperExportManager.exportReportToPdfFile(iPrinter.getPrinter(),
                                                  new File(PDF_FILE_DIR, iFileName).getPath());
                                      } catch (JRException e) {
                                          LOG.error("Unexpected error", e);
                                      }
                                      String iSubject = "Offert " + iTender.getNumber() + " från "
                                              + se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany().getName();

                                      try {
                                          if (iTender.getCustomer() != null) {
                                              if (!SSMail.sendMail(iTender.getCustomer().getEMail(), iSubject,
                                                      iFileName)) {
                                                  return;
                                              }
                                              SwingUtilities.invokeLater(
                                                      () -> markTendersAsPrinted(Collections.singletonList(iTender)));
                                          }
                                      } catch (MessagingException e) {
                                          LOG.error("Unexpected error", e);
                                          new SSErrorDialog(SSMainFrame.getInstance(), "mail.somethingwrong");
                                          return;
                                      }
                                      SSInformationDialog.showDialog(SSMainFrame.getInstance(), "mail.success");

                    });
    }

    /**
     *
     * @param iMainFrame
     * @param iOrders
     */
    public static void PickingslipReport(final SSMainFrame iMainFrame, final List<SSOrder> iOrders) {
        SSLanguageDialog iDialog = new SSLanguageDialog(iMainFrame,
                SSBundle.getBundle().getString("report.title.pickingslip"));

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final Locale iLanguage = iDialog.getLanguage();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        SSMultiPrinter iPrinter = new SSMultiPrinter();

                        for (SSOrder iOrder : iOrders) {
                            SSPickingslipPrinter iPickingslipPrinter = new SSPickingslipPrinter(
                                    iOrder, iLanguage);

                            iPrinter.addReport(iPickingslipPrinter);
                        }
                        iPrinter.preview(iMainFrame);

                    });

    }

    /**
     *
     * @param iMainFrame
     * @param iOrders
     */
    public static void DeliverynoteReport(final SSMainFrame iMainFrame, final List<SSOrder> iOrders) {
        SSLanguageDialog iDialog = new SSLanguageDialog(iMainFrame,
                SSBundle.getBundle().getString("report.title.deliverynote"));

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final Locale iLanguage = iDialog.getLanguage();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        SSMultiPrinter iPrinter = new SSMultiPrinter();

                        for (SSOrder iOrder : iOrders) {
                            SSDeliverynotePrinter iDeliverynotePrinter = new SSDeliverynotePrinter(
                                    iOrder, iLanguage);

                            iPrinter.addReport(iDeliverynotePrinter);
                        }
                        iPrinter.preview(iMainFrame);


                    });

    }

    /**
     *
     * @param iMainFrame
     * @param iPurchaseOrders
     */
    public static void PurchaseOrderReport(final SSMainFrame iMainFrame, final  List<SSPurchaseOrder> iPurchaseOrders) {
        SSLanguageDialog iDialog = new SSLanguageDialog(iMainFrame,
                SSBundle.getBundle().getString("report.title.purchaseorder"));

        iDialog.setLocationRelativeTo(iMainFrame);
        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final Locale iLanguage = iDialog.getLanguage();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        SSMultiPrinter iPrinter = new SSMultiPrinter();

                        for (SSPurchaseOrder iPurchaseOrder : iPurchaseOrders) {
                            SSPurchaseOrderPrinter iPurchaseOrderPrinter = new SSPurchaseOrderPrinter(
                                    iPurchaseOrder, iLanguage);

                            iPrinter.addReport(iPurchaseOrderPrinter);
                        }
                        iPrinter.preview(iMainFrame, () -> markPurchaseOrdersAsPrinted(iPurchaseOrders));


                    });
    }

    /**
     * Marks the purchase orders as printed and refreshes the purchase order frame. Each purchase order is read
     * again before it is saved, so that changes made while the preview was open are not overwritten.
     *
     * @param iPurchaseOrders the purchase orders that were printed, saved from the preview or sent by e-mail
     */
    private static void markPurchaseOrdersAsPrinted(List<SSPurchaseOrder> iPurchaseOrders) {
        for (SSPurchaseOrder iPurchaseOrder : iPurchaseOrders) {
            Repositories.purchaseOrders().findByPurchaseOrder(iPurchaseOrder)
                    .filter(iCurrent -> !iCurrent.isPrinted())
                    .ifPresent(iCurrent -> {
                        iCurrent.setPrinted();
                        Repositories.purchaseOrders().update(iCurrent);
                    });
        }
        SSPurchaseOrderFrame.fireTableDataChanged();
    }

    public static void EmailPurchaseOrderReport(final SSMainFrame iMainFrame, final SSPurchaseOrder iPurchaseOrder) {
        SSLanguageDialog iDialog = new SSLanguageDialog(iMainFrame,
                SSBundle.getBundle().getString("report.title.purchaseorder"));

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final Locale iLanguage = iDialog.getLanguage();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                                      SSMultiPrinter iPrinter = new SSMultiPrinter();
                                      SSPurchaseOrderPrinter iPurchaseOrderPrinter = new SSPurchaseOrderPrinter(
                                              iPurchaseOrder, iLanguage);

                                      iPrinter.addReport(iPurchaseOrderPrinter);

                                      iPrinter.generateReport();
                                      iPrinter.getPrinter();
                                      String iFileName = "inkopsorder.pdf";
                        if (!PDF_FILE_DIR.exists()) {
                            PDF_FILE_DIR.mkdirs();
                        }

                                      try {
                                          JasperExportManager.exportReportToPdfFile(iPrinter.getPrinter(),
                                                  new File(PDF_FILE_DIR, iFileName).getPath());
                                      } catch (JRException e) {
                                          LOG.error("Unexpected error", e);
                                      }
                                      String iSubject = "Inköpsorder " + iPurchaseOrder.getNumber() + " från "
                                              + se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany().getName();

                                      try {
                                          if (!SSMail.sendMail(iPurchaseOrder.getSupplier().getEMail(), iSubject,
                                                  iFileName)) {
                                              return;
                                          }
                                          SwingUtilities.invokeLater(() -> markPurchaseOrdersAsPrinted(
                                                  Collections.singletonList(iPurchaseOrder)));
                                      } catch (MessagingException e) {
                                          LOG.error("Unexpected error", e);
                                          new SSErrorDialog(SSMainFrame.getInstance(), "mail.somethingwrong");
                                          return;
                                      }
                                      SSInformationDialog.showDialog(SSMainFrame.getInstance(), "mail.success");

                    });
    }

    /**
     *
     * @param iMainFrame
     * @param iPurchaseOrders
     */
    public static void InquiryReport(final SSMainFrame iMainFrame, final  List<SSPurchaseOrder> iPurchaseOrders) {
        SSLanguageDialog iDialog = new SSLanguageDialog(iMainFrame,
                SSBundle.getBundle().getString("report.title.inquiry"));

        iDialog.setLocationRelativeTo(iMainFrame);
        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final Locale iLanguage = iDialog.getLanguage();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        SSMultiPrinter iPrinter = new SSMultiPrinter();

                        for (SSPurchaseOrder iPurchaseOrder : iPurchaseOrders) {
                            SSInquiryPrinter iInquiryPrinter = new SSInquiryPrinter(iPurchaseOrder,
                                    iLanguage);

                            iPrinter.addReport(iInquiryPrinter);
                        }
                        iPrinter.preview(iMainFrame);


                    });
    }

    public static void EmailInquiryReport(final SSMainFrame iMainFrame, final  SSPurchaseOrder iPurchaseOrder) {
        SSLanguageDialog iDialog = new SSLanguageDialog(iMainFrame,
                SSBundle.getBundle().getString("report.title.inquiry"));

        iDialog.setLocationRelativeTo(iMainFrame);
        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final Locale iLanguage = iDialog.getLanguage();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                                      SSMultiPrinter iPrinter = new SSMultiPrinter();
                                      SSInquiryPrinter iInquiryPrinter = new SSInquiryPrinter(iPurchaseOrder,
                                              iLanguage);

                                      iPrinter.addReport(iInquiryPrinter);
                                      iPrinter.generateReport();
                                      iPrinter.getPrinter();
                                      String iFileName = "forfragan.pdf";
                        if (!PDF_FILE_DIR.exists()) {
                            PDF_FILE_DIR.mkdirs();
                        }

                                      try {
                                          JasperExportManager.exportReportToPdfFile(iPrinter.getPrinter(),
                                                  new File(PDF_FILE_DIR, iFileName).getPath());
                                      } catch (JRException e) {
                                          LOG.error("Unexpected error", e);
                                      }
                                      String iSubject = "Förfrågan från "
                                              + se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany().getName();

                                      try {
                                          if (!SSMail.sendMail(iPurchaseOrder.getSupplier().getEMail(), iSubject,
                                                  iFileName)) {
                                              return;
                                          }
                                      } catch (MessagingException e) {
                                          LOG.error("Unexpected error", e);
                                          new SSErrorDialog(SSMainFrame.getInstance(), "mail.somethingwrong");
                                          return;
                                      }
                                      SSInformationDialog.showDialog(SSMainFrame.getInstance(), "mail.success");


                    });
    }

    /**
     *
     * @param iMainFrame
     * @param iInvoices
     */
    public static void ReminderReport(final SSMainFrame iMainFrame, final List<SSInvoice> iInvoices) {
        final List<SSInvoice> iAllowedInvoices = iInvoices.stream()
                .filter(SSInvoiceActionPolicy::canCreateReminder)
                .collect(Collectors.toList());
        if (iAllowedInvoices.isEmpty()) {
            return;
        }

        SSLanguageDialog iDialog = new SSLanguageDialog(iMainFrame,
                SSBundle.getBundle().getString("report.title.reminder"));

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final Locale iLanguage = iDialog.getLanguage();

        final InternalFrameAdapter iRegisterAdapter = new InternalFrameAdapter() {

            /**
             * Invoked when an internal frame has been closed.
             */
            @Override
            public void internalFrameClosed(InternalFrameEvent e) {
                if (SSQueryDialog.showDialog(iMainFrame, SSBundle.getBundle(),
                        "invoiceframe.registerremainder")
                        != JOptionPane.OK_OPTION) {
                    return;
                }
                for (SSInvoice iInvoice : iAllowedInvoices) {
                    iInvoice.setNumRemainders(iInvoice.getNumReminders() + 1);
                    se.swedsoft.bookkeeping.data.system.SSSalesContext.updateInvoice(iInvoice);
                }
            }
        };

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        Map<SSCustomer, List<SSInvoice>> iInvoicesPerCustomer = new HashMap<>();

                        for (SSInvoice iInvoice : iAllowedInvoices) {
                            SSCustomer iCustomer = iInvoice.getCustomer();

                            List<SSInvoice> iInvoicesForCustomer = iInvoicesPerCustomer.get(
                                    iCustomer);

                            if (iInvoicesForCustomer == null) {
                                iInvoicesForCustomer = new LinkedList<>();

                                iInvoicesPerCustomer.put(iCustomer, iInvoicesForCustomer);
                            }
                            iInvoicesForCustomer.add(iInvoice);
                        }
                        // Create the multi report
                        SSMultiPrinter iMultiPrinter = new SSMultiPrinter();

                        // Get the invoices for the customer
                        for (Map.Entry<SSCustomer, List<SSInvoice>> ssCustomerListEntry : iInvoicesPerCustomer.entrySet()) {
                            List<SSInvoice> iInvoicesForCustomer = ssCustomerListEntry.getValue();

                            SSReminderPrinter iPrinter = new SSReminderPrinter(
                                    iInvoicesForCustomer, ssCustomerListEntry.getKey(), iLanguage);

                            iMultiPrinter.addReport(iPrinter);
                        }
                        Map.Entry<SSCustomer, List<SSInvoice>> iSingleCustomerEntry = iInvoicesPerCustomer.size() == 1
                                ? iInvoicesPerCustomer.entrySet().iterator().next()
                                : null;
                        Runnable iEmailAction = null;
                        if (iSingleCustomerEntry != null) {
                            SSCustomer iCustomer = iSingleCustomerEntry.getKey();
                            List<SSInvoice> iCustomerInvoices = iSingleCustomerEntry.getValue();

                            iEmailAction = () -> {
                                if (iCustomer == null || !SSMail.isOk(iCustomer)) {
                                    return;
                                }
                                sendReminderByEmail(iCustomerInvoices, iCustomer, iLanguage);
                            };
                        }
                        iMultiPrinter.preview(iMainFrame, iRegisterAdapter, null, iEmailAction, true);

                    });
    }

    private static boolean sendReminderByEmail(List<SSInvoice> iInvoices, SSCustomer iCustomer, Locale iLanguage) {
        if (iInvoices == null || iInvoices.isEmpty() || iCustomer == null) {
            return false;
        }
        SSMultiPrinter iPrinter = new SSMultiPrinter();
        SSReminderPrinter iReminderPrinter = new SSReminderPrinter(iInvoices, iCustomer, iLanguage);

        iPrinter.addReport(iReminderPrinter);
        iPrinter.generateReport();
        iPrinter.getPrinter();
        String iFileName = "paminnelse.pdf";
        if (!PDF_FILE_DIR.exists()) {
            PDF_FILE_DIR.mkdirs();
        }
        try {
            JasperExportManager.exportReportToPdfFile(iPrinter.getPrinter(),
                    new File(PDF_FILE_DIR, iFileName).getPath());
        } catch (JRException e) {
            LOG.error("Unexpected error", e);
        }
        String iSubject = "Betalningspåminnelse från " + se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany().getName();

        try {
            if (!SSMail.sendMail(iCustomer.getEMail(), iSubject, iFileName)) {
                return false;
            }
        } catch (MessagingException e) {
            LOG.error("Unexpected error", e);
            new SSErrorDialog(SSMainFrame.getInstance(), "mail.somethingwrong");
            return false;
        }
        SSInformationDialog.showDialog(SSMainFrame.getInstance(), "mail.success");
        return true;
    }

    /**
     *
     * @param iMainFrame
     */
    public static void QuarterReport(final SSMainFrame iMainFrame) {
        SSQuarterReportDialog iDialog = new SSQuarterReportDialog(iMainFrame);

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final LocalDate iDate = iDialog.getLocalDate();
        final LocalDate iEndDate = iDialog.getLocalEndDate();

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        SSQuarterReportPrinter iPrinter = new SSQuarterReportPrinter(
                                Locale.getDefault(), iDate, iEndDate);

                        iPrinter.preview(iMainFrame);

                    });
    }

    // Journals

    /**
     *
     * @param iMainFrame
     */
    public static void InvoiceJournal(final SSMainFrame iMainFrame) {
        runCombinedCustomerInvoiceJournal(iMainFrame, "invoicejournal.dialog.title");
    }

    /**
     *
     * @param iMainFrame
     */
    public static void CreditInvoiceJournal(final SSMainFrame iMainFrame) {
        runCombinedCustomerInvoiceJournal(iMainFrame, "creditinvoicejournal.dialog.title");
    }

    private static void runCombinedCustomerInvoiceJournal(final SSMainFrame iMainFrame,
                                                          final String pDialogTitleKey) {
        SSAutoIncrement iAutoIncrement = se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany().getAutoIncrement();

        SSPeriodSelectionDialog iDialog = new SSPeriodSelectionDialog(iMainFrame,
                SSBundle.getBundle().getString(pDialogTitleKey));
        java.time.LocalDate prevMonth = java.time.LocalDate.now().minusMonths(1);
        LocalDate iFirstDayOfMonth = prevMonth.withDayOfMonth(1);
        LocalDate iLastDayOfMonth = prevMonth.withDayOfMonth(prevMonth.lengthOfMonth());

        iDialog.setLocalFrom(iFirstDayOfMonth);
        iDialog.setLocalTo(iLastDayOfMonth);

        iDialog.setLocationRelativeTo(iMainFrame);
        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }

        final LocalDate iFrom = iDialog.getLocalFrom();
        final LocalDate iTo = iDialog.getLocalTo();

        final List<SSInvoice> iFiltered = filterInvoicesForCombinedJournal(
                se.swedsoft.bookkeeping.data.system.SSSalesContext.getInvoices(),
                se.swedsoft.bookkeeping.data.system.SSSalesContext.getCreditInvoices(),
                iFrom,
                iTo);
        if (iFiltered.isEmpty()) {
            new SSInformationDialog(iMainFrame, "invoicejournal.dialog.norows");
            return;
        }

        final Integer iNumber = iAutoIncrement.getNumber(CUSTOMER_INVOICE_JOURNAL_COUNTER_KEY) + 1;

        List<JournalDocumentVoucher<SSInvoice>> iDocumentVouchers = generateJournalVouchers(
                iFiltered, SSInvoice::isCancelled, SSInvoice::generateVoucher);
        if (!confirmJournalBalance(iMainFrame, iDocumentVouchers,
                SSReportFactory::describeCustomerJournalDocument, "invoicejournal.validation")) {
            return;
        }

        SSVoucher iVoucher = new SSVoucher();

        iVoucher.setDescription(
                String.format(
                        SSBundle.getBundle().getString(
                                "invoicejournal.voucher.description"),
                        iNumber));
        iVoucher.setLocalDate(iTo);

        for (JournalDocumentVoucher<SSInvoice> iDocumentVoucher : iDocumentVouchers) {
            for (SSVoucherRow iRow : iDocumentVoucher.voucher().getRows()) {
                iVoucher.addVoucherRow(new SSVoucherRow(iRow));
            }
        }
        final SSVoucher iVoucher1 = SSVoucherMath.compress(iVoucher);
        iVoucher1.setSeries(
                SSAccountingContext.resolveVoucherSeriesForEventCode(
                        SSAccountingContext.VOUCHER_EVENT_CODE_CUSTOMER_INVOICE));
        assignNextVoucherNumberForSeries(iVoucher1);

        final boolean[] iHasOutput = {false};
        final Runnable iOnOutputAction = () -> iHasOutput[0] = true;

        final ActionListener iCloseListener = e -> {
                if (!canRegisterCombinedJournal(iHasOutput[0],
                        () -> SSInformationDialog.showDialog(iMainFrame, "invoicejournal.dialog.requiresoutput"))) {
                    return;
                }
                if (!hasOpenAccountingYearForVoucherDate(iVoucher1)) {
                    SSInformationDialog.showDialog(iMainFrame, "invoiceframe.voucher.badyear",
                            getVoucherAccountingYearLabel(iVoucher1));
                    return;
                }

                SSQueryDialog iDialog1 = new SSQueryDialog(iMainFrame, SSBundle.getBundle(),
                        "invoicejournal.dialog.register", iNumber, SSVoucherPrintReference.toDisplayString(iVoucher1));

                if (iDialog1.getResponce() != JOptionPane.YES_OPTION) {
                    return;
                }
                SSAccountingContext.addVoucher(iVoucher1, true);

                String iJournalNumbers = CUSTOMER_INVOICE_JOURNAL_NUMBER_PREFIX + iNumber;
                registerCombinedJournalEntries(iFiltered, iJournalNumbers, iVoucher1);
                SSNewCompany iCurrentCompany = se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany();

                iCurrentCompany.getAutoIncrement().doAutoIncrement(CUSTOMER_INVOICE_JOURNAL_COUNTER_KEY);

                se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.updateCompany(iCurrentCompany);

                if (SSVoucherFrame.getInstance() != null) {
                    SSVoucherFrame.getInstance().getModel().fireTableDataChanged();
                }

            };

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        SSInvoicejournalPrinter iPrinter1 = new SSInvoicejournalPrinter(iFiltered,
                                iNumber, iTo);

                        SSVoucherPrinter iPrinter2 = new SSVoucherPrinter(iVoucher1,
                                iPrinter1.getTitle());

                        SSMultiPrinter iPrinter = new SSMultiPrinter();

                        iPrinter.addReport(iPrinter1);
                        iPrinter.addReport(iPrinter2);

                        iPrinter.preview(iMainFrame, iCloseListener, iOnOutputAction);

                    });
    }

    /**
     * Extracts the numeric journal number from a stored journal number string such as "FA12".
     *
     * @param pJournalNumbers the stored journal numbers, may be null
     * @return the first number found, or null if none
     */
    public static Integer parseCustomerJournalNumber(String pJournalNumbers) {
        if (pJournalNumbers == null) {
            return null;
        }
        java.util.regex.Matcher iMatcher = java.util.regex.Pattern.compile("\\d+").matcher(pJournalNumbers);
        return iMatcher.find() ? Integer.valueOf(iMatcher.group()) : null;
    }

    static List<SSInvoice> filterInvoicesByJournalNumber(List<SSInvoice> pInvoices,
                                                         List<SSCreditInvoice> pCreditInvoices,
                                                         Integer pJournalNumber) {
        List<SSInvoice> iResult = new LinkedList<>();
        if (pJournalNumber == null) {
            return iResult;
        }
        List<SSInvoice> iAll = new LinkedList<>();
        if (pInvoices != null) {
            iAll.addAll(pInvoices);
        }
        if (pCreditInvoices != null) {
            iAll.addAll(pCreditInvoices);
        }
        for (SSInvoice iInvoice : iAll) {
            if (pJournalNumber.equals(parseCustomerJournalNumber(iInvoice.getJournalNumbers()))) {
                iResult.add(iInvoice);
            }
        }
        return iResult;
    }

    static LocalDate resolveJournalReprintDate(List<SSInvoice> pInvoices) {
        LocalDate iLatest = null;
        for (SSInvoice iInvoice : pInvoices) {
            LocalDate iDate = iInvoice.getLocalDate();
            if (iDate != null && (iLatest == null || iDate.isAfter(iLatest))) {
                iLatest = iDate;
            }
        }
        return iLatest;
    }

    /**
     * Shows the customer invoice journal report again for an already registered journal.
     * Only the invoice pages are shown; no voucher is created and no data is modified.
     *
     * @param iMainFrame    the main frame
     * @param pJournalNumber the registered journal number
     */
    public static void reprintCustomerInvoiceJournal(final SSMainFrame iMainFrame, final Integer pJournalNumber) {
        final List<SSInvoice> iInvoices = filterInvoicesByJournalNumber(
                se.swedsoft.bookkeeping.data.system.SSSalesContext.getInvoices(),
                se.swedsoft.bookkeeping.data.system.SSSalesContext.getCreditInvoices(),
                pJournalNumber);

        if (iInvoices.isEmpty()) {
            new SSInformationDialog(iMainFrame, "invoicejournal.dialog.reprint.norows");
            return;
        }
        final LocalDate iDate = resolveJournalReprintDate(iInvoices);

        SSProgressDialog.runProgress(iMainFrame,
                () -> new SSInvoicejournalPrinter(iInvoices, pJournalNumber, iDate, true).preview(iMainFrame));
    }

    static List<SSInvoice> filterInvoicesForCombinedJournal(List<SSInvoice> pInvoices,
                                                            List<SSCreditInvoice> pCreditInvoices,
                                                            LocalDate pFrom,
                                                            LocalDate pTo) {
        // Keep invoice and credit-invoice as separate entries in the selection list.
        List<SSInvoice> iCombinedInvoices = new LinkedList<>();
        if (pInvoices != null) {
            iCombinedInvoices.addAll(pInvoices);
        }
        if (pCreditInvoices != null) {
            iCombinedInvoices.addAll(pCreditInvoices);
        }
        return iCombinedInvoices.stream()
                .filter(iInvoice -> !iInvoice.isEntered()
                        && SSInvoiceMath.inPeriod(iInvoice, pFrom, pTo))
                .collect(Collectors.toList());
    }

    static void registerCombinedJournalEntries(List<SSInvoice> pInvoices,
                                               String pJournalNumbers,
                                               SSVoucher pVoucher) {
        registerCombinedJournalEntries(pInvoices, pJournalNumbers, pVoucher, SSReportFactory::persistJournaledInvoice);
    }

    static void registerCombinedJournalEntries(List<SSInvoice> pInvoices,
                                               String pJournalNumbers,
                                               SSVoucher pVoucher,
                                               Consumer<SSInvoice> pPersistAction) {
        for (SSInvoice iInvoice : pInvoices) {
            if (iInvoice.isEntered()) {
                continue;
            }
            iInvoice.setJournalNumbers(pJournalNumbers);
            iInvoice.setVoucher(pVoucher);
            iInvoice.setEntered();
            pPersistAction.accept(iInvoice);
        }
    }

    static boolean canRegisterCombinedJournal(boolean pHasOutput, Runnable pShowMissingOutputMessage) {
        if (!pHasOutput) {
            pShowMissingOutputMessage.run();
            return false;
        }
        return true;
    }

    /**
     * A journal document together with the voucher generated for it.
     *
     * @param document the invoice or credit invoice
     * @param voucher  the voucher generated for the document
     * @param <T>      the document type
     */
    record JournalDocumentVoucher<T>(T document, SSVoucher voucher) {

        /**
         * @return the debet sum of the voucher rounded to two decimals
         */
        BigDecimal debetSum() {
            return SSVoucherMath.getDebetSum(voucher).setScale(2, RoundingMode.HALF_UP);
        }

        /**
         * @return the credit sum of the voucher rounded to two decimals
         */
        BigDecimal creditSum() {
            return SSVoucherMath.getCreditSum(voucher).setScale(2, RoundingMode.HALF_UP);
        }

        /**
         * @return true if debet and credit are exactly equal to two decimals
         */
        boolean isBalanced() {
            return debetSum().compareTo(creditSum()) == 0;
        }
    }

    /**
     * Generates one voucher per non-cancelled document, in list order.
     *
     * @param pDocuments  the documents to generate vouchers for
     * @param pCancelled  returns true for cancelled documents, which are skipped
     * @param pGenerator  generates the voucher for a document
     * @param <T>         the document type
     * @return the generated vouchers
     */
    static <T> List<JournalDocumentVoucher<T>> generateJournalVouchers(List<T> pDocuments,
                                                                     Predicate<T> pCancelled,
                                                                     Function<T, SSVoucher> pGenerator) {
        List<JournalDocumentVoucher<T>> iResult = new LinkedList<>();
        for (T iDocument : pDocuments) {
            if (pCancelled.test(iDocument)) {
                continue;
            }
            iResult.add(new JournalDocumentVoucher<>(iDocument, pGenerator.apply(iDocument)));
        }
        return iResult;
    }

    /**
     * @param pVouchers the generated journal vouchers
     * @param <T>       the document type
     * @return the vouchers whose debet and credit sums differ
     */
    static <T> List<JournalDocumentVoucher<T>> findUnbalancedJournalVouchers(
            List<JournalDocumentVoucher<T>> pVouchers) {
        return pVouchers.stream()
                .filter(iVoucher -> !iVoucher.isBalanced())
                .collect(Collectors.toList());
    }

    /**
     * Builds an HTML list with one line per unbalanced document.
     *
     * @param pUnbalanced the unbalanced vouchers
     * @param pLabel      returns the display label for a document
     * @param pRowKey     bundle key for one line, formatted with label, debet and credit
     * @param <T>         the document type
     * @return the HTML lines
     */
    static <T> String buildJournalBalanceErrorList(List<JournalDocumentVoucher<T>> pUnbalanced,
                                                   Function<T, String> pLabel,
                                                   String pRowKey) {
        String iRowFormat = SSBundle.getBundle().getString(pRowKey);
        StringBuilder iBuilder = new StringBuilder();
        for (JournalDocumentVoucher<T> iVoucher : pUnbalanced) {
            iBuilder.append(String.format(iRowFormat,
                    pLabel.apply(iVoucher.document()),
                    iVoucher.debetSum(),
                    iVoucher.creditSum()));
            iBuilder.append("<br>");
        }
        return iBuilder.toString();
    }

    /**
     * Shows the result of the journal balance check.
     *
     * @param iMainFrame  the main frame
     * @param pVouchers   the generated journal vouchers
     * @param pLabel      returns the display label for a document
     * @param pBundleKey  bundle key prefix for the dialogs
     * @param <T>         the document type
     * @return true if all vouchers balance and the journal may continue
     */
    private static <T> boolean confirmJournalBalance(SSMainFrame iMainFrame,
                                                     List<JournalDocumentVoucher<T>> pVouchers,
                                                     Function<T, String> pLabel,
                                                     String pBundleKey) {
        List<JournalDocumentVoucher<T>> iUnbalanced = findUnbalancedJournalVouchers(pVouchers);
        if (iUnbalanced.isEmpty()) {
            SSInformationDialog.showDialog(iMainFrame, pBundleKey + ".ok");
            return true;
        }
        new SSErrorDialog(iMainFrame, pBundleKey + ".failed",
                buildJournalBalanceErrorList(iUnbalanced, pLabel, pBundleKey + ".row"));
        return false;
    }

    static String describeCustomerJournalDocument(SSInvoice pInvoice) {
        String iTypeKey = pInvoice instanceof SSCreditInvoice
                ? "invoicejournal.documenttype.creditinvoice"
                : "invoicejournal.documenttype.invoice";
        return SSBundle.getBundle().getString(iTypeKey) + " " + pInvoice.getNumber();
    }

    static String describeSupplierJournalDocument(SSSupplierInvoice pInvoice) {
        String iTypeKey = pInvoice instanceof SSSupplierCreditInvoice
                ? "supplierinvoicejournal.documenttype.creditinvoice"
                : "supplierinvoicejournal.documenttype.invoice";
        return SSBundle.getBundle().getString(iTypeKey) + " " + pInvoice.getNumber();
    }

    static List<SSInpayment> filterInpaymentsByJournalNumber(List<SSInpayment> pInpayments,
                                                             Integer pJournalNumber) {
        List<SSInpayment> iResult = new LinkedList<>();
        if (pJournalNumber == null || pInpayments == null) {
            return iResult;
        }
        for (SSInpayment iInpayment : pInpayments) {
            if (pJournalNumber.equals(parseCustomerJournalNumber(iInpayment.getJournalNumbers()))) {
                iResult.add(iInpayment);
            }
        }
        return iResult;
    }

    static LocalDate resolveInpaymentJournalReprintDate(List<SSInpayment> pInpayments) {
        LocalDate iLatest = null;
        for (SSInpayment iInpayment : pInpayments) {
            LocalDate iDate = iInpayment.getLocalDate();
            if (iDate != null && (iLatest == null || iDate.isAfter(iLatest))) {
                iLatest = iDate;
            }
        }
        return iLatest;
    }

    /**
     * Shows the inpayment journal report again for an already registered journal.
     * No voucher is created and no data is modified.
     *
     * @param iMainFrame     the main frame
     * @param pJournalNumber the registered journal number
     */
    public static void reprintInpaymentJournal(final SSMainFrame iMainFrame, final Integer pJournalNumber) {
        final List<SSInpayment> iInpayments = filterInpaymentsByJournalNumber(
                Repositories.inpayments().findAll(), pJournalNumber);

        if (iInpayments.isEmpty()) {
            new SSInformationDialog(iMainFrame, "inpaymentjournal.dialog.reprint.norows");
            return;
        }
        final LocalDate iDate = resolveInpaymentJournalReprintDate(iInpayments);

        SSProgressDialog.runProgress(iMainFrame,
                () -> new SSInpaymentjournalPrinter(iInpayments, pJournalNumber, iDate, true).preview(iMainFrame));
    }

    static List<SSOutpayment> filterOutpaymentsByJournalNumber(List<SSOutpayment> pOutpayments,
                                                               Integer pJournalNumber) {
        List<SSOutpayment> iResult = new LinkedList<>();
        if (pJournalNumber == null || pOutpayments == null) {
            return iResult;
        }
        for (SSOutpayment iOutpayment : pOutpayments) {
            if (pJournalNumber.equals(parseCustomerJournalNumber(iOutpayment.getJournalNumbers()))) {
                iResult.add(iOutpayment);
            }
        }
        return iResult;
    }

    static LocalDate resolveOutpaymentJournalReprintDate(List<SSOutpayment> pOutpayments) {
        LocalDate iLatest = null;
        for (SSOutpayment iOutpayment : pOutpayments) {
            LocalDate iDate = iOutpayment.getLocalDate();
            if (iDate != null && (iLatest == null || iDate.isAfter(iLatest))) {
                iLatest = iDate;
            }
        }
        return iLatest;
    }

    /**
     * Shows the outpayment journal report again for an already registered journal.
     * No voucher is created and no data is modified.
     *
     * @param iMainFrame     the main frame
     * @param pJournalNumber the registered journal number
     */
    public static void reprintOutpaymentJournal(final SSMainFrame iMainFrame, final Integer pJournalNumber) {
        final List<SSOutpayment> iOutpayments = filterOutpaymentsByJournalNumber(
                Repositories.outpayments().findAll(), pJournalNumber);

        if (iOutpayments.isEmpty()) {
            new SSInformationDialog(iMainFrame, "outpaymentjournal.dialog.reprint.norows");
            return;
        }
        final LocalDate iDate = resolveOutpaymentJournalReprintDate(iOutpayments);

        SSProgressDialog.runProgress(iMainFrame,
                () -> new SSOutpaymentjournalPrinter(iOutpayments, pJournalNumber, iDate, true).preview(iMainFrame));
    }

    static String buildInpaymentJournalVoucherDescription(Integer pJournalNumber, Collection<Integer> pInvoiceNumbers) {
        String iDescription = String.format(
                SSBundle.getBundle().getString("inpaymentjournal.voucher.description"),
                pJournalNumber);
        String iInvoiceNumbers = joinInpaymentInvoiceNumbers(pInvoiceNumbers);

        if (iInvoiceNumbers.isEmpty()) {
            return iDescription;
        }
        return iDescription + ", "
                + String.format(
                        SSBundle.getBundle().getString("inpaymentjournal.voucher.invoicedescription"),
                        iInvoiceNumbers);
    }

    static String buildOutpaymentJournalVoucherDescription(Integer pJournalNumber,
                                                           Collection<Integer> pInvoiceNumbers) {
        String iDescription = String.format(
                SSBundle.getBundle().getString("outpaymentjournal.voucher.description"),
                pJournalNumber);
        String iInvoiceNumbers = joinInpaymentInvoiceNumbers(pInvoiceNumbers);

        if (iInvoiceNumbers.isEmpty()) {
            return iDescription;
        }
        return iDescription + ", "
                + String.format(
                        SSBundle.getBundle().getString("outpaymentjournal.voucher.invoicedescription"),
                        iInvoiceNumbers);
    }

    private static Set<Integer> collectOutpaymentInvoiceNumbers(List<SSOutpayment> pOutpayments) {
        Set<Integer> iInvoiceNumbers = new LinkedHashSet<>();

        if (pOutpayments == null) {
            return iInvoiceNumbers;
        }
        for (SSOutpayment iOutpayment : pOutpayments) {
            if (iOutpayment == null || iOutpayment.getRows() == null) {
                continue;
            }
            for (SSOutpaymentRow iRow : iOutpayment.getRows()) {
                if (iRow == null || iRow.getInvoiceNr() == null) {
                    continue;
                }
                iInvoiceNumbers.add(iRow.getInvoiceNr());
            }
        }
        return iInvoiceNumbers;
    }

    private static Set<Integer> collectInpaymentInvoiceNumbers(List<SSInpayment> pInpayments) {
        Set<Integer> iInvoiceNumbers = new LinkedHashSet<>();

        if (pInpayments == null || pInpayments.isEmpty()) {
            return iInvoiceNumbers;
        }
        for (SSInpayment iInpayment : pInpayments) {
            if (iInpayment == null || iInpayment.getRows() == null) {
                continue;
            }
            for (SSInpaymentRow iRow : iInpayment.getRows()) {
                if (iRow == null || iRow.getInvoiceNr() == null) {
                    continue;
                }
                iInvoiceNumbers.add(iRow.getInvoiceNr());
            }
        }
        return iInvoiceNumbers;
    }

    static String joinInpaymentInvoiceNumbers(Collection<Integer> pInvoiceNumbers) {
        if (pInvoiceNumbers == null || pInvoiceNumbers.isEmpty()) {
            return "";
        }
        return pInvoiceNumbers.stream()
                .filter(Objects::nonNull)
                .map(String::valueOf)
                .collect(Collectors.joining(", "));
    }

    private static void persistJournaledInvoice(SSInvoice pInvoice) {
        if (pInvoice instanceof SSCreditInvoice) {
            se.swedsoft.bookkeeping.data.system.SSSalesContext.updateCreditInvoice((SSCreditInvoice) pInvoice);
        } else {
            se.swedsoft.bookkeeping.data.system.SSSalesContext.updateInvoice(pInvoice);
        }
    }

    private static void assignNextVoucherNumberForSeries(SSVoucher pVoucher) {
        if (pVoucher == null) {
            return;
        }
        SSNewAccountingYear iVoucherYear = SSAccountingContext.resolveAccountingYearForVoucherDate(
                pVoucher.getLocalDate());
        String iSeries = pVoucher.getSeries() == null
                ? "A"
                : pVoucher.getSeries().trim().toUpperCase(Locale.ROOT);
        if (iSeries.isEmpty()) {
            iSeries = "A";
        }
        pVoucher.setSeries(iSeries);

        int iNextNumber = 1;
        try {
            iNextNumber = Repositories.voucherSeriesCounters()
                    .findByYearAndSeries(iVoucherYear.getId(), iSeries)
                    .map(iRow -> ((Number) iRow.get("last_number")).intValue() + 1)
                    .orElse(1);
        } catch (SQLException e) {
            LOG.warn("Failed to read voucher series counter for series '{}'", iSeries, e);
        }
        while (Repositories.vouchers().findBySeriesAndNumber(iVoucherYear, iSeries, iNextNumber).isPresent()) {
            iNextNumber++;
        }
        pVoucher.setNumber(iNextNumber);
    }

    private static boolean hasOpenAccountingYearForVoucherDate(SSVoucher pVoucher) {
        SSNewAccountingYear iCurrentYear = se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentYear();
        if (iCurrentYear == null || pVoucher == null || pVoucher.getLocalDate() == null) {
            return false;
        }
        LocalDate iVoucherDate = pVoucher.getLocalDate();
        return !iVoucherDate.isBefore(iCurrentYear.getLocalFrom())
                && !iVoucherDate.isAfter(iCurrentYear.getLocalTo());
    }

    private static String getVoucherAccountingYearLabel(SSVoucher pVoucher) {
        if (pVoucher == null || pVoucher.getLocalDate() == null) {
            return "????";
        }
        return Integer.toString(pVoucher.getLocalDate().getYear());
    }

    /**
     *
     * @param iMainFrame
     */
    public static void InpaymentJournal(final SSMainFrame iMainFrame) {
        SSAutoIncrement iAutoIncrement = se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany().getAutoIncrement();

        SSPeriodSelectionDialog iDialog = new SSPeriodSelectionDialog(iMainFrame,
                SSBundle.getBundle().getString("inpaymentjournal.dialog.title"));

        java.time.LocalDate prevMonth = java.time.LocalDate.now().minusMonths(1);
        LocalDate iFirstDayOfMonth = prevMonth.withDayOfMonth(1);
        LocalDate iLastDayOfMonth = prevMonth.withDayOfMonth(prevMonth.lengthOfMonth());

        iDialog.setLocalFrom(iFirstDayOfMonth);
        iDialog.setLocalTo(iLastDayOfMonth);

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
            return;
        }
        List<SSInpayment> iInpayments = Repositories.inpayments().findAll();

        final LocalDate iFrom = iDialog.getLocalFrom();
        final LocalDate iTo = iDialog.getLocalTo();

        final List<SSInpayment> iFiltered = iInpayments.stream()
                .filter(iInpayment -> !iInpayment.isEntered()
                        && SSInpaymentMath.inPeriod(iInpayment, iFrom, iTo))
                .collect(Collectors.toList());
        if (iFiltered.isEmpty()) {
            new SSInformationDialog(iMainFrame, "inpaymentjournal.dialog.norows");
            return;
        }

        final Integer iNumber = iAutoIncrement.getNumber("inpaymentjournal") + 1;

        SSVoucher iVoucher = new SSVoucher();

        iVoucher.setDescription(buildInpaymentJournalVoucherDescription(
                iNumber,
                collectInpaymentInvoiceNumbers(iFiltered)));
        iVoucher.setLocalDate(iTo);

        for (SSInpayment iInpayment : iFiltered) {
            SSVoucher iCurrent = iInpayment.generateVoucher();

            for (SSVoucherRow iRow : iCurrent.getRows()) {
                iVoucher.addVoucherRow(new SSVoucherRow(iRow));
            }
        }
        final SSVoucher iVoucher1 = SSVoucherMath.compress(iVoucher);
        iVoucher1.setSeries(
                SSAccountingContext.resolveVoucherSeriesForEventCode(
                        SSAccountingContext.VOUCHER_EVENT_CODE_INPAYMENT));
        assignNextVoucherNumberForSeries(iVoucher1);

        final boolean[] iHasOutput = {false};
        final Runnable iOnOutputAction = () -> iHasOutput[0] = true;

        final ActionListener iCloseListener = e -> {
                if (!canRegisterCombinedJournal(iHasOutput[0],
                        () -> SSInformationDialog.showDialog(iMainFrame, "inpaymentjournal.dialog.requiresoutput"))) {
                    return;
                }

                SSQueryDialog iDialog1 = new SSQueryDialog(iMainFrame, SSBundle.getBundle(),
                        "inpaymentjournal.dialog.register", iNumber, iVoucher1.getNumber());

                if (iDialog1.getResponce() != JOptionPane.YES_NO_OPTION) {
                    return;
                }
                // Mark all invoices as entered
                for (SSInpayment iInpayment : iFiltered) {
                    iInpayment.setJournalNumbers(String.valueOf(iNumber));
                    iInpayment.setEntered();
                    Repositories.inpayments().update(iInpayment);
                }
                // Auto increment the invoice journal counter.
                SSNewCompany iCurrentCompany = se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany();

                iCurrentCompany.getAutoIncrement().doAutoIncrement("inpaymentjournal");
                se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.updateCompany(iCurrentCompany);

                // Add the voucher to the database.
                se.swedsoft.bookkeeping.data.system.SSAccountingContext.addVoucher(iVoucher1, false);

                if (SSVoucherFrame.getInstance() != null) {
                    SSVoucherFrame.getInstance().getModel().fireTableDataChanged();
                }

            };

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        SSInpaymentjournalPrinter iPrinter1 = new SSInpaymentjournalPrinter(
                                iFiltered, iNumber, iTo);

                        SSVoucherPrinter            iPrinter2 = new SSVoucherPrinter(iVoucher1,
                                iPrinter1.getTitle());

                        SSMultiPrinter iPrinter = new SSMultiPrinter();

                        iPrinter.addReport(iPrinter1);
                        iPrinter.addReport(iPrinter2);

                        iPrinter.preview(iMainFrame, iCloseListener, iOnOutputAction);

                    });

    }

    /**
     *
     * @param iMainFrame
     */
    public static void SupplierInvoiceJournal(final SSMainFrame iMainFrame) {
       runCombinedSupplierJournal(iMainFrame,
               "supplierinvoicejournal.dialog.title",
               "supplierinvoicejournal.dialog.norows",
               "supplierinvoicejournal.voucher.description",
               "supplierinvoicejournal.dialog.register",
               SUPPLIER_INVOICE_JOURNAL_COUNTER_KEY);
    }

    /**
     *
     * @param iMainFrame
     */
    public static void SupplierCreditInvoiceJournal(final SSMainFrame iMainFrame) {
       runCombinedSupplierJournal(iMainFrame,
               "suppliercreditinvoicejournal.dialog.title",
               "suppliercreditinvoicejournal.dialog.norows",
               "suppliercreditinvoicejournal.voucher.description",
               "suppliercreditinvoicejournal.dialog.register",
               SUPPLIER_INVOICE_JOURNAL_COUNTER_KEY);
    }

    private static void runCombinedSupplierJournal(final SSMainFrame iMainFrame,
           final String pDialogTitleKey,
           final String pNoRowsKey,
           final String pVoucherDescriptionKey,
           final String pRegisterDialogKey,
           final String pCounterKey) {
       SSAutoIncrement iAutoIncrement = se.swedsoft.bookkeeping.data.system.SSCompanyYearContext
               .getCurrentCompany().getAutoIncrement();

       SSPeriodSelectionDialog iDialog = new SSPeriodSelectionDialog(iMainFrame,
               SSBundle.getBundle().getString(pDialogTitleKey));

       java.time.LocalDate prevMonth = java.time.LocalDate.now().minusMonths(1);
       LocalDate iFirstDayOfMonth = prevMonth.withDayOfMonth(1);
       LocalDate iLastDayOfMonth = prevMonth.withDayOfMonth(prevMonth.lengthOfMonth());

       iDialog.setLocalFrom(iFirstDayOfMonth);
       iDialog.setLocalTo(iLastDayOfMonth);

       iDialog.setLocationRelativeTo(iMainFrame);

       if (iDialog.showDialog() != JOptionPane.OK_OPTION) {
           return;
       }

       final LocalDate iFrom = iDialog.getLocalFrom();
       final LocalDate iTo = iDialog.getLocalTo();

       final List<SSSupplierInvoice> iFiltered = filterSupplierInvoicesForCombinedJournal(
               Repositories.supplierInvoices().findAll(),
               Repositories.supplierCreditInvoices().findAll(),
               iFrom,
               iTo);
       if (iFiltered.isEmpty()) {
           new SSInformationDialog(iMainFrame, pNoRowsKey);
           return;
       }

       final Integer iNumber = iAutoIncrement.getNumber(pCounterKey) + 1;

       List<JournalDocumentVoucher<SSSupplierInvoice>> iDocumentVouchers = generateJournalVouchers(
               iFiltered, SSSupplierInvoice::isCancelled, SSSupplierInvoice::generateVoucher);
       if (!confirmJournalBalance(iMainFrame, iDocumentVouchers,
               SSReportFactory::describeSupplierJournalDocument, "supplierinvoicejournal.validation")) {
           return;
       }

       SSVoucher iVoucher = new SSVoucher();
       iVoucher.setDescription(
               String.format(
                       SSBundle.getBundle().getString(pVoucherDescriptionKey),
                       iNumber));
       iVoucher.setLocalDate(iTo);

       for (JournalDocumentVoucher<SSSupplierInvoice> iDocumentVoucher : iDocumentVouchers) {
           for (SSVoucherRow iRow : iDocumentVoucher.voucher().getRows()) {
               iVoucher.addVoucherRow(new SSVoucherRow(iRow));
           }
       }

       final SSVoucher iVoucher1 = SSVoucherMath.compress(iVoucher);
       iVoucher1.setSeries(
               SSAccountingContext.resolveVoucherSeriesForEventCode(
                       SSAccountingContext.VOUCHER_EVENT_CODE_SUPPLIER_INVOICE));
       assignNextVoucherNumberForSeries(iVoucher1);

       final boolean[] iHasOutput = {false};
       final Runnable iOnOutputAction = () -> iHasOutput[0] = true;

       final ActionListener iCloseListener = e -> {
               if (!canRegisterCombinedJournal(iHasOutput[0],
                       () -> SSInformationDialog.showDialog(iMainFrame, "supplierinvoicejournal.dialog.requiresoutput"))) {
                   return;
               }
               if (!hasOpenAccountingYearForVoucherDate(iVoucher1)) {
                   SSInformationDialog.showDialog(iMainFrame, "invoiceframe.voucher.badyear",
                           getVoucherAccountingYearLabel(iVoucher1));
                   return;
               }

               SSQueryDialog iDialog1 = new SSQueryDialog(iMainFrame, SSBundle.getBundle(),
                       pRegisterDialogKey, iNumber,
                       SSVoucherPrintReference.toDisplayString(iVoucher1));
               if (iDialog1.getResponce() != JOptionPane.YES_OPTION) {
                   return;
               }

               registerCombinedSupplierJournalEntries(iFiltered, String.valueOf(iNumber), iVoucher1);

               SSNewCompany iCurrentCompany = se.swedsoft.bookkeeping.data.system.SSCompanyYearContext
                       .getCurrentCompany();
               iCurrentCompany.getAutoIncrement().doAutoIncrement(pCounterKey);
               se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.updateCompany(iCurrentCompany);
               se.swedsoft.bookkeeping.data.system.SSAccountingContext.addVoucher(iVoucher1, true);

               if (SSVoucherFrame.getInstance() != null) {
                   SSVoucherFrame.getInstance().getModel().fireTableDataChanged();
               }
           };

       SSProgressDialog.runProgress(iMainFrame,
               () -> {
                       final SSPrinter iReportPrinter = new SSSupplierInvoicejournalPrinter(
                               iFiltered, iNumber, iTo);

                       final SSVoucherPrinter iPrinter2 = new SSVoucherPrinter(iVoucher1,
                               iReportPrinter.getTitle());

                       final SSMultiPrinter iPrinter = new SSMultiPrinter();
                       iPrinter.addReport(iReportPrinter);
                       iPrinter.addReport(iPrinter2);

                      iPrinter.preview(iMainFrame, iCloseListener, iOnOutputAction);
                   });
    }

    static List<SSSupplierInvoice> filterSupplierInvoicesByJournalNumber(List<SSSupplierInvoice> pInvoices,
            List<SSSupplierCreditInvoice> pCreditInvoices, Integer pJournalNumber) {
        List<SSSupplierInvoice> iResult = new LinkedList<>();
        if (pJournalNumber == null) {
            return iResult;
        }
        List<SSSupplierInvoice> iAll = new LinkedList<>();
        if (pInvoices != null) {
            iAll.addAll(pInvoices);
        }
        if (pCreditInvoices != null) {
            iAll.addAll(pCreditInvoices);
        }
        for (SSSupplierInvoice iInvoice : iAll) {
            if (pJournalNumber.equals(parseCustomerJournalNumber(iInvoice.getJournalNumbers()))) {
                iResult.add(iInvoice);
            }
        }
        return iResult;
    }

    static LocalDate resolveSupplierJournalReprintDate(List<SSSupplierInvoice> pInvoices) {
        LocalDate iLatest = null;
        for (SSSupplierInvoice iInvoice : pInvoices) {
            LocalDate iDate = iInvoice.getLocalDate();
            if (iDate != null && (iLatest == null || iDate.isAfter(iLatest))) {
                iLatest = iDate;
            }
        }
        return iLatest;
    }

    /**
     * Shows the supplier invoice journal report again for an already registered journal.
     * Only the invoice pages are shown; no voucher is created and no data is modified.
     *
     * @param iMainFrame     the main frame
     * @param pJournalNumber the registered journal number
     */
    public static void reprintSupplierInvoiceJournal(final SSMainFrame iMainFrame, final Integer pJournalNumber) {
        final List<SSSupplierInvoice> iInvoices = filterSupplierInvoicesByJournalNumber(
                Repositories.supplierInvoices().findAll(),
                Repositories.supplierCreditInvoices().findAll(),
                pJournalNumber);

        if (iInvoices.isEmpty()) {
            new SSInformationDialog(iMainFrame, "supplierinvoicejournal.dialog.reprint.norows");
            return;
        }
        final LocalDate iDate = resolveSupplierJournalReprintDate(iInvoices);

        SSProgressDialog.runProgress(iMainFrame,
                () -> new SSSupplierInvoicejournalPrinter(iInvoices, pJournalNumber, iDate, true)
                        .preview(iMainFrame));
    }

    private static List<SSSupplierInvoice> filterSupplierInvoicesForCombinedJournal(
            List<SSSupplierInvoice> pInvoices,
            List<SSSupplierCreditInvoice> pCreditInvoices,
            LocalDate pFrom,
            LocalDate pTo) {
        List<SSSupplierInvoice> iCombinedInvoices = new LinkedList<>();
        if (pInvoices != null) {
            iCombinedInvoices.addAll(pInvoices);
        }
        if (pCreditInvoices != null) {
            iCombinedInvoices.addAll(pCreditInvoices);
        }
        return iCombinedInvoices.stream()
                .filter(iInvoice -> !iInvoice.isEntered()
                        && SSSupplierInvoiceMath.inPeriod(iInvoice, pFrom, pTo))
                .collect(Collectors.toList());
    }

    static void registerCombinedSupplierJournalEntries(List<SSSupplierInvoice> pInvoices,
                                                       String pJournalNumbers,
                                                       SSVoucher pVoucher) {
        registerCombinedSupplierJournalEntries(pInvoices, pJournalNumbers, pVoucher,
                SSReportFactory::persistJournaledSupplierInvoice);
    }

    static void registerCombinedSupplierJournalEntries(List<SSSupplierInvoice> pInvoices,
                                                       String pJournalNumbers,
                                                       SSVoucher pVoucher,
                                                       Consumer<SSSupplierInvoice> pPersistAction) {
        for (SSSupplierInvoice iInvoice : pInvoices) {
            if (iInvoice.isEntered()) {
                continue;
            }
            iInvoice.setJournalNumbers(pJournalNumbers);
            iInvoice.setVoucher(pVoucher);
            iInvoice.setEntered();
            pPersistAction.accept(iInvoice);
        }
    }

    private static void persistJournaledSupplierInvoice(SSSupplierInvoice pInvoice) {
        if (pInvoice instanceof SSSupplierCreditInvoice) {
            Repositories.supplierCreditInvoices().update((SSSupplierCreditInvoice) pInvoice);
        } else {
            Repositories.supplierInvoices().update(pInvoice);
        }
    }

    /**
     *
     * @param iMainFrame
     */
    public static void OutpaymentJournal(final SSMainFrame iMainFrame) {
        SSAutoIncrement iAutoIncrement = se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany().getAutoIncrement();

        SSPeriodSelectionDialog iDialog = new SSPeriodSelectionDialog(iMainFrame,
                SSBundle.getBundle().getString("outpaymentjournal.dialog.title"));

        java.time.LocalDate prevMonth = java.time.LocalDate.now().minusMonths(1);
        LocalDate iFirstDayOfMonth = prevMonth.withDayOfMonth(1);
        LocalDate iLastDayOfMonth = prevMonth.withDayOfMonth(prevMonth.lengthOfMonth());

        iDialog.setLocalFrom(iFirstDayOfMonth);
        iDialog.setLocalTo(iLastDayOfMonth);

        iDialog.setLocationRelativeTo(iMainFrame);
        int iResponce = iDialog.showDialog();

        if (iResponce != JOptionPane.OK_OPTION) {
            return;
        }
        List<SSOutpayment> iOutpayments = Repositories.outpayments().findAll();

        final LocalDate iFrom = iDialog.getLocalFrom();
        final LocalDate iTo = iDialog.getLocalTo();

        final List<SSOutpayment> iFiltered = iOutpayments.stream()
                .filter(iOutpayment -> !iOutpayment.isEntered()
                        && SSOutpaymentMath.inPeriod(iOutpayment, iFrom, iTo))
                .collect(Collectors.toList());
        if (iFiltered.isEmpty()) {
            new SSInformationDialog(iMainFrame, "outpaymentjournal.dialog.norows");
            return;
        }

        final Integer iNumber = iAutoIncrement.getNumber("outpaymentjournal") + 1;

        SSVoucher iVoucher = new SSVoucher();

        iVoucher.setDescription(buildOutpaymentJournalVoucherDescription(
                iNumber,
                collectOutpaymentInvoiceNumbers(iFiltered)));
        iVoucher.setLocalDate(iTo);

        for (SSOutpayment iOutpayment : iFiltered) {
            SSVoucher iCurrent = iOutpayment.generateVoucher();

            for (SSVoucherRow iRow : iCurrent.getRows()) {
                iVoucher.addVoucherRow(new SSVoucherRow(iRow));
            }
        }
        final SSVoucher iVoucher1 = SSVoucherMath.compress(iVoucher);
        iVoucher1.setSeries(
                SSAccountingContext.resolveVoucherSeriesForEventCode(
                        SSAccountingContext.VOUCHER_EVENT_CODE_OUTPAYMENT));
        assignNextVoucherNumberForSeries(iVoucher1);

        final boolean[] iHasOutput = {false};
        final Runnable iOnOutputAction = () -> iHasOutput[0] = true;

        final ActionListener iCloseListener = e -> {
                if (!canRegisterCombinedJournal(iHasOutput[0],
                        () -> SSInformationDialog.showDialog(iMainFrame, "outpaymentjournal.dialog.requiresoutput"))) {
                    return;
                }

                SSQueryDialog iDialog1 = new SSQueryDialog(iMainFrame, SSBundle.getBundle(),
                        "outpaymentjournal.dialog.register", iNumber,
                        iVoucher1.getNumber());
                int iResponce1 = iDialog1.getResponce();

                if (iResponce1 != JOptionPane.YES_NO_OPTION) {
                    return;
                }

                // Mark all outpayments as entered
                for (SSOutpayment iOutpayment : iFiltered) {
                    iOutpayment.setJournalNumbers(String.valueOf(iNumber));
                    iOutpayment.setEntered();
                    Repositories.outpayments().update(iOutpayment);
                }
                // Auto increment the invoice journal counter.
                SSNewCompany iCurrentCompany = se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.getCurrentCompany();

                iCurrentCompany.getAutoIncrement().doAutoIncrement("outpaymentjournal");
                se.swedsoft.bookkeeping.data.system.SSCompanyYearContext.updateCompany(iCurrentCompany);
                // Add the voucher to the database.
                se.swedsoft.bookkeeping.data.system.SSAccountingContext.addVoucher(iVoucher1, false);

                if (SSVoucherFrame.getInstance() != null) {
                    SSVoucherFrame.getInstance().getModel().fireTableDataChanged();
                }

            };

        SSProgressDialog.runProgress(iMainFrame,
                () -> {

                        SSOutpaymentjournalPrinter iPrinter1 = new SSOutpaymentjournalPrinter(
                                iFiltered, iNumber, iTo);

                        SSVoucherPrinter            iPrinter2 = new SSVoucherPrinter(iVoucher1,
                                iPrinter1.getTitle());

                        SSMultiPrinter iPrinter = new SSMultiPrinter();

                        iPrinter.addReport(iPrinter1);
                        iPrinter.addReport(iPrinter2);

                        iPrinter.preview(iMainFrame, iCloseListener, iOnOutputAction);

                    });

    }

}
