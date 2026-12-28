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
        if (iVoucher.isEdited()) {
            // Can only be changed by a correction voucher with reversed amounts
            viewDialog(iMainFrame, iVoucher);
            return;
        }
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
        if (iVoucher.getCorrectedBy() != null) {
            SSInformationDialog.showDialog(iMainFrame, "voucherframe.alreadyedited",
                    formatVoucherReference(iVoucher));
            return;
        }
        Boolean iCopyReverse = SSCopyReversedVoucherDialog.showDialog(iMainFrame, iVoucher);

        if (iCopyReverse == null) {
            return;
        }

        if (!iCopyReverse) {
            editDescriptionAndDateDialog(iMainFrame, iVoucher);
            return;
        }

        final SSDialog       iDialog = new SSDialog(iMainFrame,
                SSBundle.getBundle().getString("voucherframe.copy.title"));
        final SSVoucherPanel iPanel = new SSVoucherPanel(iDialog);
        iPanel.setDebetCreditCalculatorEnabled(true);
        iPanel.setMarkRowButtonVisible(false);
        iPanel.setDeleteRowButtonVisible(true);
        iPanel.setReversedCorrection(createCorrectionVoucher(iVoucher));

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
     * Shows a registered voucher without letting anything be changed.
     */
    private static void viewDialog(final SSMainFrame iMainFrame, SSVoucher iVoucher) {
        final SSDialog       iDialog = new SSDialog(iMainFrame,
                SSBundle.getBundle().getString("voucherframe.view.title"));
        final SSVoucherPanel iPanel = new SSVoucherPanel(iDialog);

        iPanel.setReadOnlyVoucher(iVoucher);
        iPanel.addCancelAction(e -> iDialog.closeDialog());

        iDialog.add(iPanel.getPanel(), BorderLayout.CENTER);
        iDialog.setSize(800, 600);
        iDialog.setLocationRelativeTo(iMainFrame);
        iDialog.setVisible();
    }

    /**
     * Lets the user change the description and date of a registered voucher, without creating a new voucher.
     */
    private static void editDescriptionAndDateDialog(final SSMainFrame iMainFrame, final SSVoucher iVoucher) {
        final SSDialog       iDialog = new SSDialog(iMainFrame,
                SSBundle.getBundle().getString("voucherframe.copy.title"));
        final SSVoucherPanel iPanel = new SSVoucherPanel(iDialog);

        iPanel.setMarkRowButtonVisible(false);
        iPanel.setDeleteRowButtonVisible(true);
        iPanel.setDescriptionAndDateEditing(iVoucher);

        iPanel.addOkAction(e -> {
            if (registerDescriptionAndDate(iMainFrame, iDialog, iPanel)) {
                iDialog.closeDialog();
            }
        });
        iPanel.addCancelAction(e -> iDialog.closeDialog());

        iDialog.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                iPanel.commitDate();
                if (!iPanel.isValid() || iPanel.getVoucher().hasSameDescriptionAndDate(iVoucher)
                        || SSQueryDialog.showDialog(iMainFrame, SSBundle.getBundle(),
                        "voucherframe.saveonclose") != JOptionPane.OK_OPTION) {
                    return;
                }
                registerDescriptionAndDate(iMainFrame, iDialog, iPanel);
            }
        });

        iDialog.add(iPanel.getPanel(), BorderLayout.CENTER);
        iDialog.setSize(800, 600);
        iDialog.setLocationRelativeTo(iMainFrame);
        iDialog.setVisible();
    }

    /**
     * Registers the changed description and date if they differ from the stored ones, otherwise tells the user why not.
     *
     * @return true if the dialog is to be closed
     */
    private static boolean registerDescriptionAndDate(SSMainFrame iMainFrame, SSDialog iDialog, SSVoucherPanel iPanel) {
        iPanel.commitDate();
        if (!iPanel.getDate().isInCurrentAccountYear()) {
            new SSErrorDialog(new JFrame(), "voucherpanel.badyear");
            return false;
        }

        SSVoucher iChanged = iPanel.getVoucher();
        SSVoucher iStored = SSAccountingContext.getVoucher(iChanged).orElse(null);
        if (iStored == null) {
            new SSErrorDialog(iMainFrame, "voucherframe.vouchergone", formatVoucherReference(iChanged));
            return true;
        }
        if (iStored.isEdited() || iStored.getCorrectedBy() != null) {
            // Changed by another user while the dialog was open
            new SSInformationDialog(iDialog, "voucherframe.alreadyedited", formatVoucherReference(iStored));
            return true;
        }
        if (iStored.hasSameDescriptionAndDate(iChanged)) {
            new SSInformationDialog(iDialog, "voucherframe.nochange");
            return false;
        }

        saveDescriptionAndDate(iStored, iChanged);
        SSVoucherFrame.updateEditedVoucher(iStored, SSAccountingContext.getVoucher(iStored).orElse(iStored));
        return true;
    }

    /**
     * Saves a changed description and date in the edited columns of a voucher and marks it as edited. The original
     * description, date and registration timestamp are kept.
     *
     * @param stored the voucher as it is stored
     * @param changed a copy of the voucher with the changed description and date
     */
    static void saveDescriptionAndDate(SSVoucher stored, SSVoucher changed) {
        String signature = System.getProperty("user.name", "");

        stored.setEditedDescription(changed.getDescription());
        stored.setEditedLocalDate(changed.getLocalDate());
        stored.setEditedRDate(SSDateUtil.now());
        stored.setEditedSignature(
                signature.substring(0, Math.min(signature.length(), SSVoucher.SIGNATURE_MAX_LENGTH)));
        stored.setEdited(true);
        SSAccountingContext.updateVoucher(stored);
    }

    /**
     * Creates a correction voucher for the given voucher, without saving it. The rows are copied with reversed
     * amounts and the login name as signature, and the date is the one that applies now for the original.
     *
     * @param original the voucher to correct
     * @return the correction voucher
     */
    static SSVoucher createCorrectionVoucher(SSVoucher original) {
        SSVoucher correction = new SSVoucher(original);

        correction.doAutoIncrecement();
        SSVoucherMath.copyRows(original, correction, true);
        LocalDateTime now = SSDateUtil.now();
        String signature = System.getProperty("user.name");
        for (SSVoucherRow row : correction.getRows()) {
            row.setEditedDateTime(now);
            row.setEditedSignature(signature);
        }
        correction.setLocalDate(original.getCurrentLocalDate());
        correction.setDescription(
                String.format(
                        SSBundle.getBundle().getString("voucherframe.correctsdescription"),
                        formatVoucherReference(original), original.getCurrentDescription()));
        correction.setCorrects(original);
        // These belong to the original voucher
        correction.setSignature(null);
        correction.setEditedDescription(null);
        correction.setEditedLocalDate(null);
        correction.setEditedRDate(null);
        correction.setEditedSignature(null);
        correction.setEdited(false);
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
