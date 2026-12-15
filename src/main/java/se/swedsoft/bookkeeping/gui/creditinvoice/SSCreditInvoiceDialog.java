package se.swedsoft.bookkeeping.gui.creditinvoice;


import se.swedsoft.bookkeeping.calc.math.SSOrderMath;
import se.swedsoft.bookkeeping.calc.math.SSTenderMath;
import se.swedsoft.bookkeeping.calc.math.SSVoucherMath;
import se.swedsoft.bookkeeping.data.SSCreditInvoice;
import se.swedsoft.bookkeeping.data.SSInvoice;
import se.swedsoft.bookkeeping.data.SSNewAccountingYear;
import se.swedsoft.bookkeeping.data.SSVoucher;
import se.swedsoft.bookkeeping.data.system.SSAccountingContext;
import se.swedsoft.bookkeeping.data.system.SSCompanyYearContext;
import se.swedsoft.bookkeeping.data.system.SSDB;
import se.swedsoft.bookkeeping.data.system.SSSalesContext;
import se.swedsoft.bookkeeping.gui.SSMainFrame;
import se.swedsoft.bookkeeping.gui.creditinvoice.dialog.SSSelectInvoiceDialog;
import se.swedsoft.bookkeeping.gui.creditinvoice.panel.SSCreditInvoicePanel;
import se.swedsoft.bookkeeping.gui.invoice.SSInvoiceFrame;
import se.swedsoft.bookkeeping.gui.util.SSBundle;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSDialog;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSInformationDialog;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSErrorDialog;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSQueryDialog;
import se.swedsoft.bookkeeping.util.SSDateUtil;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ResourceBundle;


/**
 * User: Andreas Lago
 * Date: 2006-okt-10
 * Time: 13:22:12
 */
public class SSCreditInvoiceDialog {

    private static ResourceBundle bundle = SSBundle.getBundle();

    private SSCreditInvoiceDialog() {}

    /**
     *
     * @param iMainFrame
     * @param iInvoice
     * @param pModel
     */
    public static void editDialog(final SSMainFrame iMainFrame, SSCreditInvoice iInvoice, final AbstractTableModel pModel) {
        final SSDialog             iDialog = new SSDialog(iMainFrame,
                bundle.getString("creditinvoiceframe.edit.title"));
        final SSCreditInvoicePanel iPanel = new SSCreditInvoicePanel(iDialog);
        final boolean iReadOnly = shouldOpenReadOnly(iInvoice);
        final boolean iKonteringPossibleMode = shouldOpenKonteringPossibleMode(iInvoice);

        if (shouldShowEditLockedInfo(iInvoice)) {
            SSInformationDialog.showDialog(iMainFrame, "creditinvoiceframe.editlocked");
        }

        iPanel.setCreditInvoice(new SSCreditInvoice(iInvoice));
        iPanel.setSavecustomerandproductsSelected(false);
        if (iKonteringPossibleMode) {
            iPanel.setKonteringPossibleMode();
        } else {
            iPanel.setReadOnlyMode(iReadOnly);
        }

        iDialog.add(iPanel.getPanel(), BorderLayout.CENTER);

        final ActionListener iSaveAction = e -> {

                SSCreditInvoice iInvoice1 = iPanel.getCreditInvoice();
                boolean iSaveVoucher = false;

                if (iPanel.isVoucherGenerated() && !iInvoice1.isEntered() && !iInvoice1.isCancelled()) {
                    int iResponse = SSQueryDialog.showDialog(iMainFrame, SSBundle.getBundle(),
                            "invoiceframe.voucher.saveonclose");

                    iSaveVoucher = iResponse == JOptionPane.OK_OPTION;
                } else if (iInvoice1.isEntered()) {
                    new SSInformationDialog(iMainFrame, "creditinvoiceframe.entered");
                }

                if (iSaveVoucher) {
                    if (!isVoucherBalanced(iInvoice1.getVoucher())) {
                        SSQueryDialog.showDialog(iMainFrame, JOptionPane.DEFAULT_OPTION,
                                "invoiceframe.voucher.notbalanced");
                        return;
                    }
                    if (!hasOpenAccountingYearForVoucherDate(iInvoice1.getVoucher())) {
                        SSInformationDialog.showDialog(iMainFrame, "invoiceframe.voucher.badyear",
                                getVoucherAccountingYearLabel(iInvoice1.getVoucher()));
                        return;
                    }
                    iInvoice1.getVoucher().setSeries(
                            SSAccountingContext.resolveVoucherSeriesForEventCode(
                                    SSAccountingContext.VOUCHER_EVENT_CODE_CUSTOMER_INVOICE));
                    SSAccountingContext.addVoucher(iInvoice1.getVoucher(), false);
                    iInvoice1.setEntered();
                } else if (!iInvoice1.isEntered()) {
                    iInvoice1.setVoucher(new SSVoucher());
                }

                SSSalesContext.updateCreditInvoice(iInvoice1);

                if (iPanel.doSaveCustomerAndProducts()) {
                    SSOrderMath.addCustomerAndProducts(iInvoice1);
                }
                SSCreditInvoiceFrame.fireTableDataChanged();
                if (SSInvoiceFrame.getInstance() != null) {
                    SSInvoiceFrame.getInstance().updateFrame();
                }
                if (SSCreditInvoiceFrame.getInstance() != null) {
                    SSCreditInvoiceFrame.getInstance().updateFrame();
                }
                iPanel.dispose();
                iDialog.closeDialog();

            };

        iPanel.addOkAction(iSaveAction);

        iPanel.addCancelAction(e -> {

                iPanel.dispose();
                iDialog.closeDialog();

            });
        iDialog.addWindowListener(
                new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (iPanel.isReadOnlyMode()) {
                    return;
                }
                if (!iPanel.isValid()) {
                    return;
                }

                if (SSQueryDialog.showDialog(iMainFrame, SSBundle.getBundle(),
                        "creditinvoiceframe.saveonclose")
                        != JOptionPane.OK_OPTION) {
                    return;
                }

                iSaveAction.actionPerformed(null);
            }
        });

        iDialog.setSize(800, 600);
        iDialog.setLocationRelativeTo(iMainFrame);
        iDialog.setVisible();
    }

    static boolean shouldShowEditLockedInfo(SSCreditInvoice pInvoice) {
        return !canEditCreditInvoice(pInvoice);
    }

    static boolean shouldOpenReadOnly(SSCreditInvoice pInvoice) {
        return !canEditCreditInvoice(pInvoice);
    }

    static boolean shouldOpenKonteringPossibleMode(SSCreditInvoice pInvoice) {
        return pInvoice != null
                && !pInvoice.isEntered()
                && !pInvoice.isCancelled()
                && !canEditCreditInvoice(pInvoice);
    }

    /**
     *
     * @param iMainFrame
     * @param pModel
     */
    public static void newDialog(final SSMainFrame iMainFrame, final AbstractTableModel pModel) {
        // Get the sales to credit

        SSInvoice iCrediting = SSSelectInvoiceDialog.showDialog(iMainFrame);

        if (iCrediting == null) {
            new SSErrorDialog(iMainFrame, "creditinvoiceframe.creditinvoicenoinvoice");
            return;
        } else if (iCrediting.getNumber() == -1) {
            return;
        }

        newDialog(iMainFrame, iCrediting, pModel);
    }

    /**
     *
     * @param iMainFrame
     * @param iCrediting
     * @param pModel
     */
    public static void newDialog(final SSMainFrame iMainFrame, SSInvoice iCrediting, final AbstractTableModel pModel) {
        final SSDialog             iDialog = new SSDialog(iMainFrame,
                bundle.getString("creditinvoiceframe.new.title"));
        final SSCreditInvoicePanel iPanel = new SSCreditInvoicePanel(iDialog);
        SSCreditInvoice iCreditInvoice = new SSCreditInvoice(iCrediting);

        iCreditInvoice.setNumber(null);

        iPanel.setCreditInvoice(iCreditInvoice);

        iDialog.add(iPanel.getPanel(), BorderLayout.CENTER);

        final ActionListener iSaveAction = e -> {

                SSCreditInvoice iInvoice = iPanel.getCreditInvoice();
                boolean iSaveVoucher = false;

                if (iPanel.isVoucherGenerated() && !iInvoice.isEntered() && !iInvoice.isCancelled()) {
                    iInvoice.generateVoucher();
                    int iResponse = SSQueryDialog.showDialog(iMainFrame, SSBundle.getBundle(),
                            "invoiceframe.voucher.saveonclose");

                    iSaveVoucher = iResponse == JOptionPane.OK_OPTION;
                } else if (iInvoice.isEntered()) {
                    new SSInformationDialog(iMainFrame, "creditinvoiceframe.entered");
                }

                if (iSaveVoucher) {
                    if (!isVoucherBalanced(iInvoice.getVoucher())) {
                        SSQueryDialog.showDialog(iMainFrame, JOptionPane.DEFAULT_OPTION,
                                "invoiceframe.voucher.notbalanced");
                        return;
                    }
                    if (!hasOpenAccountingYearForVoucherDate(iInvoice.getVoucher())) {
                        SSInformationDialog.showDialog(iMainFrame, "invoiceframe.voucher.badyear",
                                getVoucherAccountingYearLabel(iInvoice.getVoucher()));
                        return;
                    }
                    iInvoice.getVoucher().setSeries(
                            SSAccountingContext.resolveVoucherSeriesForEventCode(
                                    SSAccountingContext.VOUCHER_EVENT_CODE_CUSTOMER_INVOICE));
                    SSAccountingContext.addVoucher(iInvoice.getVoucher(), false);
                    iInvoice.setEntered();
                } else if (!iInvoice.isEntered()) {
                    iInvoice.setVoucher(new SSVoucher());
                }

                SSSalesContext.addCreditInvoice(iInvoice);

                if (iPanel.doSaveCustomerAndProducts()) {
                    SSTenderMath.addCustomerAndProducts(iInvoice);
                }
                SSCreditInvoiceFrame.fireTableDataChanged();
                if (SSInvoiceFrame.getInstance() != null) {
                    SSInvoiceFrame.getInstance().updateFrame();
                }
                if (SSCreditInvoiceFrame.getInstance() != null) {
                    SSCreditInvoiceFrame.getInstance().updateFrame();
                }
                iPanel.dispose();
                iDialog.closeDialog();

            };

        iPanel.addOkAction(iSaveAction);

        iPanel.addCancelAction(e -> {

                iPanel.dispose();
                iDialog.closeDialog();

            });
        iDialog.addWindowListener(
                new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (!iPanel.isValid()) {
                    return;
                }

                if (SSQueryDialog.showDialog(iMainFrame, SSBundle.getBundle(),
                        "creditinvoiceframe.saveonclose")
                        != JOptionPane.OK_OPTION) {
                    return;
                }

                iSaveAction.actionPerformed(null);
            }
        });

        iDialog.setSize(800, 600);
        iDialog.setLocationRelativeTo(iMainFrame);
        iDialog.setVisible();
    }

    /**
     *
     * @param iMainFrame
     * @param iCreditInvoice
     * @param pModel
     */
    public static void copyDialog(final SSMainFrame iMainFrame, SSCreditInvoice iCreditInvoice, final AbstractTableModel pModel) {
        final SSDialog             iDialog = new SSDialog(iMainFrame,
                bundle.getString("creditinvoiceframe.copy.title"));
        final SSCreditInvoicePanel iPanel = new SSCreditInvoicePanel(iDialog);

        SSCreditInvoice iNew = new SSCreditInvoice(iCreditInvoice);

        iNew.setLocalDate(SSDateUtil.today());
        iNew.setNumber(null);
        iNew.setEntered(false);
        iNew.setPrinted(false);
        if (iCreditInvoice.getCrediting() == null) {
            new SSErrorDialog(iMainFrame, "creditinvoiceframe.creditinvoicenoinvoice");
            return;
        }
        iPanel.setCreditInvoice(iNew);

        iDialog.add(iPanel.getPanel(), BorderLayout.CENTER);

        final ActionListener iSaveAction = e -> {

                SSCreditInvoice iInvoice = iPanel.getCreditInvoice();
                boolean iSaveVoucher = false;

                if (iPanel.isVoucherGenerated() && !iInvoice.isEntered() && !iInvoice.isCancelled()) {
                    iInvoice.generateVoucher();
                    int iResponse = SSQueryDialog.showDialog(iMainFrame, SSBundle.getBundle(),
                            "invoiceframe.voucher.saveonclose");

                    iSaveVoucher = iResponse == JOptionPane.OK_OPTION;
                } else if (iInvoice.isEntered()) {
                    new SSInformationDialog(iMainFrame, "creditinvoiceframe.entered");
                }

                if (iSaveVoucher) {
                    if (!isVoucherBalanced(iInvoice.getVoucher())) {
                        SSQueryDialog.showDialog(iMainFrame, JOptionPane.DEFAULT_OPTION,
                                "invoiceframe.voucher.notbalanced");
                        return;
                    }
                    if (!hasOpenAccountingYearForVoucherDate(iInvoice.getVoucher())) {
                        SSInformationDialog.showDialog(iMainFrame, "invoiceframe.voucher.badyear",
                                getVoucherAccountingYearLabel(iInvoice.getVoucher()));
                        return;
                    }
                    iInvoice.getVoucher().setSeries(
                            SSAccountingContext.resolveVoucherSeriesForEventCode(
                                    SSAccountingContext.VOUCHER_EVENT_CODE_CUSTOMER_INVOICE));
                    SSAccountingContext.addVoucher(iInvoice.getVoucher(), false);
                    iInvoice.setEntered();
                } else if (!iInvoice.isEntered()) {
                    iInvoice.setVoucher(new SSVoucher());
                }

                SSSalesContext.addCreditInvoice(iInvoice);

                if (iPanel.doSaveCustomerAndProducts()) {
                    SSTenderMath.addCustomerAndProducts(iInvoice);
                }
                SSCreditInvoiceFrame.fireTableDataChanged();
                if (SSInvoiceFrame.getInstance() != null) {
                    SSInvoiceFrame.getInstance().updateFrame();
                }
                if (SSCreditInvoiceFrame.getInstance() != null) {
                    SSCreditInvoiceFrame.getInstance().updateFrame();
                }
                iPanel.dispose();
                iDialog.closeDialog();

            };

        iPanel.addOkAction(iSaveAction);

        iPanel.addCancelAction(e -> {

                iPanel.dispose();
                iDialog.closeDialog();

            });
        iDialog.addWindowListener(
                new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (!iPanel.isValid()) {
                    return;
                }

                if (SSQueryDialog.showDialog(iMainFrame, SSBundle.getBundle(),
                        "creditinvoiceframe.saveonclose")
                        != JOptionPane.OK_OPTION) {
                    return;
                }

                iSaveAction.actionPerformed(null);
            }
        });

        iDialog.setSize(800, 600);
        iDialog.setLocationRelativeTo(iMainFrame);
        iDialog.setVisible();
    }

    private static boolean isVoucherBalanced(SSVoucher pVoucher) {
        if (pVoucher == null) {
            return false;
        }
        BigDecimal iDebetMinusCredit = SSVoucherMath.getDebetMinusCreditSum(pVoucher);
        return iDebetMinusCredit.setScale(2, RoundingMode.HALF_UP).signum() == 0;
    }

    private static boolean hasOpenAccountingYearForVoucherDate(SSVoucher pVoucher) {
        SSNewAccountingYear iCurrentYear = SSCompanyYearContext.getCurrentYear();
        if (iCurrentYear == null || pVoucher == null) {
            return false;
        }
        LocalDate iVoucherDate = pVoucher.getLocalDate();
        if (iVoucherDate == null) {
            return false;
        }
        return !iVoucherDate.isBefore(iCurrentYear.getLocalFrom())
                && !iVoucherDate.isAfter(iCurrentYear.getLocalTo());
    }

    private static String getVoucherAccountingYearLabel(SSVoucher pVoucher) {
        if (pVoucher == null || pVoucher.getLocalDate() == null) {
            return "????";
        }
        return Integer.toString(pVoucher.getLocalDate().getYear());
    }

    private static boolean canEditCreditInvoice(SSCreditInvoice pInvoice) {
        return pInvoice != null
                && !pInvoice.isPrinted()
                && !pInvoice.isEntered()
                && !pInvoice.isCancelled();
    }
}
