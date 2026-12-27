package se.swedsoft.bookkeeping.gui.voucher;


import se.swedsoft.bookkeeping.calc.math.SSVoucherMath;
import se.swedsoft.bookkeeping.data.SSVoucher;
import se.swedsoft.bookkeeping.data.SSVoucherRow;
import se.swedsoft.bookkeeping.data.SSVoucherTemplate;
import se.swedsoft.bookkeeping.data.system.SSAccountingContext;

import se.swedsoft.bookkeeping.gui.SSMainFrame;
import se.swedsoft.bookkeeping.gui.util.SSBundle;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSDialog;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSErrorDialog;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSInformationDialog;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSQueryDialog;
import se.swedsoft.bookkeeping.gui.voucher.dialogs.SSAddAccountDialog;
import se.swedsoft.bookkeeping.gui.voucher.dialogs.SSCopyReversedVoucherDialog;
import se.swedsoft.bookkeeping.gui.voucher.panel.SSVoucherPanel;
import se.swedsoft.bookkeeping.util.SSDateUtil;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalDateTime;
import java.util.LinkedList;
import java.util.Locale;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * User: Andreas Lago
 * Date: 2006-nov-03
 * Time: 15:48:37
 */
public class SSVoucherDialog {    private static final Logger LOG = LoggerFactory.getLogger(SSVoucherDialog.class);

    private SSVoucherDialog() {}

    /**
     *
     * @param iMainFrame
     * @param pModel
     */
    public static void newDialog(final SSMainFrame iMainFrame, final AbstractTableModel pModel) {
        final SSDialog       iDialog = new SSDialog(iMainFrame,
                SSBundle.getBundle().getString("voucherframe.new.title"));
        final SSVoucherPanel iPanel = new SSVoucherPanel(iDialog);
        iPanel.setDebetCreditCalculatorEnabled(true);

        iPanel.setVoucher(new SSVoucher(), false, false);
        iPanel.setMarkRowButtonVisible(false);
        iPanel.setDeleteRowButtonVisible(true);

        iDialog.add(iPanel.getPanel(), BorderLayout.CENTER);

        iPanel.addOkAction(
                e -> {

                        SSVoucher iVoucher = iPanel.getVoucher();

                        if (!iPanel.getDate().isInCurrentAccountYear()) {
                            new SSErrorDialog(new JFrame(), "voucherpanel.badyear");
                            iPanel.setVoucher(iVoucher, false, false);
                            return;
                        }

                        SSAccountingContext.addVoucher(iVoucher, false);
                        iPanel.markUsedTemplates();

                        if (iPanel.isStoreAsTemplate()) {
                            SSAccountingContext.addVoucherTemplate(new SSVoucherTemplate(iVoucher));
                            iPanel.updateAccounts();
                        }
                        SSVoucherFrame.fireTableDataChanged();

                        if (iPanel.doReopen()) {
                            try {
                                Thread.sleep(500);
                            } catch (InterruptedException e1) {
                                LOG.error("Unexpected error", e1);
                            }
                            iPanel.setVoucher(new SSVoucher(), false, false);
                            iPanel.updateAccounts();
                            return;
                        }
                        iDialog.closeDialog();

                    });

        iPanel.addCancelAction(e -> {

                iDialog.closeDialog();

            });

        iPanel.addAddAccountAction(e -> {

                SSAddAccountDialog.showDialog(iMainFrame);
                iPanel.updateAccounts();

            });

        iDialog.addWindowListener(
                new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (SSQueryDialog.showDialog(iMainFrame, SSBundle.getBundle(),
                        "voucherframe.saveonclose")
                        != JOptionPane.OK_OPTION) {
                    return;
                }
                if (!iPanel.isValid()) {
                    return;
                }
                if (!iPanel.getDate().isInCurrentAccountYear()) {
                    new SSErrorDialog(new JFrame(), "voucherpanel.badyear");
                    return;
                }
                SSVoucher iVoucher = iPanel.getVoucher();

                SSAccountingContext.addVoucher(iVoucher, false);
                iPanel.markUsedTemplates();
                SSVoucherFrame.fireTableDataChanged();
            }
        });
        iDialog.setSize(800, 600);
        iDialog.setLocationRelativeTo(iMainFrame);
        iDialog.showDialog();
    }

    /**
     *
     * @param iMainFrame
     * @param iVoucher
     * @param pModel
     */
    public static void editDialog(final SSMainFrame iMainFrame, SSVoucher iVoucher, final AbstractTableModel pModel) {
        final SSDialog       iDialog = new SSDialog(iMainFrame,
                SSBundle.getBundle().getString("voucherframe.edit.title"));
        final SSVoucherPanel iPanel = new SSVoucherPanel(iDialog);
        iPanel.setDebetCreditCalculatorEnabled(true);
        final SSVoucher iOriginalVoucher = new SSVoucher(iVoucher);

        iPanel.setMarkRowButtonVisible(true);
        iPanel.setDeleteRowButtonVisible(true);
        iPanel.setVoucher(new SSVoucher(iVoucher), true, false);

        iDialog.add(iPanel.getPanel(), BorderLayout.CENTER);

        iPanel.addOkAction(
                e -> {

                        SSVoucher iVoucher1 = iPanel.getVoucher();

                        if (!iPanel.getDate().isInCurrentAccountYear()) {
                            new SSErrorDialog(new JFrame(), "voucherpanel.badyear");
                            iPanel.setVoucher(iVoucher1, true, true);
                            return;
                        }

                        SSAccountingContext.updateVoucher(iVoucher1);
                        iPanel.markUsedTemplates();
                        Optional<SSVoucher> iSavedVoucher = SSAccountingContext.getVoucher(iVoucher1);

                        if (iPanel.isStoreAsTemplate()) {
                            SSAccountingContext.addVoucherTemplate(new SSVoucherTemplate(iVoucher1));
                            iPanel.updateAccounts();
                        }
                        SSVoucherFrame.updateEditedVoucher(iOriginalVoucher,
                                iSavedVoucher.orElse(iVoucher1));
                        iDialog.closeDialog();

                        if (iPanel.doReopen()) {
                            try {
                                Thread.sleep(500);
                            } catch (InterruptedException e1) {
                                LOG.error("Unexpected error", e1);
                            }
                            newDialog(iMainFrame, pModel);
                        }

                    });

        iPanel.addCancelAction(e -> {

                iDialog.closeDialog();

            });

        iPanel.addAddAccountAction(e -> {

                SSAddAccountDialog.showDialog(iMainFrame);
                iPanel.updateAccounts();

            });

        iDialog.addWindowListener(
                new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (!iPanel.isValid()
                        || SSQueryDialog.showDialog(iMainFrame, SSBundle.getBundle(),
                        "voucherframe.saveonclose")
                                != JOptionPane.OK_OPTION) {
                    return;
                }
                if (!iPanel.getDate().isInCurrentAccountYear()) {
                    new SSErrorDialog(new JFrame(), "voucherpanel.badyear");
                    return;
                }
                SSVoucher iVoucher = iPanel.getVoucher();

                SSAccountingContext.updateVoucher(iVoucher);
                iPanel.markUsedTemplates();
                Optional<SSVoucher> iSavedVoucher = SSAccountingContext.getVoucher(iVoucher);
                SSVoucherFrame.updateEditedVoucher(iOriginalVoucher, iSavedVoucher.orElse(iVoucher));
            }
        });
        iDialog.setSize(800, 600);
        iDialog.setLocationRelativeTo(iMainFrame);
        iDialog.setVisible();
    }

    /**
     *
     * @param iMainFrame
     * @param iVoucher
     * @param pModel
     */
    public static void copyDialog(final SSMainFrame iMainFrame, SSVoucher iVoucher, final AbstractTableModel pModel) {
        final SSDialog       iDialog = new SSDialog(iMainFrame,
                SSBundle.getBundle().getString("voucherframe.copy.title"));
        final SSVoucherPanel iPanel = new SSVoucherPanel(iDialog);
        iPanel.setDebetCreditCalculatorEnabled(true);

        if (iVoucher.getCorrectedBy() != null) {
            SSInformationDialog.showDialog(iMainFrame, "voucherframe.alreadyedited",
                    formatVoucherReference(iVoucher));
            return;
        }
        Boolean iCopyReverse = SSCopyReversedVoucherDialog.showDialog(iMainFrame, iVoucher);

        if (iCopyReverse == null) {
            return;
        }

        SSVoucher iNew = createCorrectionVoucher(iVoucher, iCopyReverse);

        iPanel.setMarkRowButtonVisible(false);
        iPanel.setDeleteRowButtonVisible(true);
        if (iCopyReverse) {
            iPanel.setReversedCorrection(iNew);
        } else {
            iPanel.setVoucher(iNew, false, false);
        }

        final SSVoucher iOriginal = iVoucher;

        iDialog.add(iPanel.getPanel(), BorderLayout.CENTER);

        iPanel.addOkAction(
                e -> {

                        SSVoucher iVoucher1 = iPanel.getVoucher();

                        if (!iPanel.getDate().isInCurrentAccountYear()) {
                            new SSErrorDialog(new JFrame(), "voucherpanel.badyear");
                            iPanel.setVoucher(iVoucher1, false, false);
                            return;
                        }

                        saveCorrectionVoucher(iOriginal, iVoucher1);
                        iPanel.markUsedTemplates();
                        if (iPanel.isStoreAsTemplate()) {
                            SSAccountingContext.addVoucherTemplate(new SSVoucherTemplate(iVoucher1));
                            iPanel.updateAccounts();
                        }
                        SSVoucherFrame.fireTableDataChanged();
                        iDialog.closeDialog();

                        if (iPanel.doReopen()) {
                            try {
                                Thread.sleep(500);
                            } catch (InterruptedException e1) {
                                LOG.error("Unexpected error", e1);
                            }
                            newDialog(iMainFrame, pModel);
                        }

                    });

        iPanel.addCancelAction(e -> {

                iDialog.closeDialog();

            });

        iPanel.addAddAccountAction(e -> {

                SSAddAccountDialog.showDialog(iMainFrame);
                iPanel.updateAccounts();

            });

        iDialog.addWindowListener(
                new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (!iPanel.isValid()
                        || SSQueryDialog.showDialog(iMainFrame, SSBundle.getBundle(),
                        "voucherframe.saveonclose")
                                != JOptionPane.OK_OPTION) {
                    return;
                }

                if (!iPanel.getDate().isInCurrentAccountYear()) {
                    new SSErrorDialog(new JFrame(), "voucherpanel.badyear");
                    return;
                }
                SSVoucher iVoucher = iPanel.getVoucher();

                saveCorrectionVoucher(iOriginal, iVoucher);
                iPanel.markUsedTemplates();
                SSVoucherFrame.fireTableDataChanged();
            }
        });
        iDialog.setSize(800, 600);
        iDialog.setLocationRelativeTo(iMainFrame);
        iDialog.setVisible();
    }

    /**
     * Creates a correction voucher for the given voucher, without saving it.
     *
     * @param original the voucher to correct
     * @param reversed true to copy the rows with reversed amounts, the date of the original and the login name as
     *                 signature, false to start without rows
     * @return the correction voucher
     */
    static SSVoucher createCorrectionVoucher(SSVoucher original, boolean reversed) {
        SSVoucher correction = new SSVoucher(original);

        correction.doAutoIncrecement();
        if (reversed) {
            SSVoucherMath.copyRows(original, correction, true);
            LocalDateTime now = SSDateUtil.now();
            String signature = System.getProperty("user.name");
            for (SSVoucherRow row : correction.getRows()) {
                row.setEditedDateTime(now);
                row.setEditedSignature(signature);
            }
        } else {
            correction.setVoucherRows(new LinkedList<>());
            correction.setLocalDate(SSVoucherMath.getNextVoucherLocalDate());
        }
        correction.setDescription(
                String.format(
                        SSBundle.getBundle().getString("voucherframe.correctsdescription"),
                        formatVoucherReference(original), original.getDescription()));
        correction.setCorrects(original);
        return correction;
    }

    /**
     * Saves a new correction voucher and marks the original voucher as corrected by it. The voucher and its signed
     * rows get the same timestamp.
     *
     * @param original the voucher being corrected
     * @param correction the new voucher, created as a copy of the original
     */
    static void saveCorrectionVoucher(SSVoucher original, SSVoucher correction) {
        LocalDateTime registered = SSDateUtil.now();
        correction.setRDate(registered);
        for (SSVoucherRow row : correction.getRows()) {
            if (row.getEditedDateTime() != null) {
                row.setEditedDateTime(registered);
            }
        }
        SSAccountingContext.addVoucher(correction, false);

        original.setCorrectedBy(correction);
        SSAccountingContext.updateVoucher(original);
    }

    static String formatVoucherReference(SSVoucher voucher) {
        if (voucher == null) {
            return "";
        }
        String series = voucher.getSeries();
        if (series == null || series.trim().isEmpty()) {
            return Integer.toString(voucher.getNumber());
        }
        return series.trim().toUpperCase(Locale.ROOT) + voucher.getNumber();
    }
}
