package se.swedsoft.bookkeeping.gui.voucher.dialogs;


import se.swedsoft.bookkeeping.data.SSVoucher;
import se.swedsoft.bookkeeping.gui.SSMainFrame;
import se.swedsoft.bookkeeping.gui.util.SSBundle;
import se.swedsoft.bookkeeping.gui.util.SSButtonPanel;
import se.swedsoft.bookkeeping.gui.util.dialogs.SSDialog;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;


/**
 *
 */
public class SSCopyReversedVoucherDialog extends SSDialog {

    private JPanel iPanel;
    private JCheckBox iCopyReverse;

    private JTextField iVerificationName;
    private SSButtonPanel iButtonPanel;

    public SSCopyReversedVoucherDialog(SSMainFrame iDialog) {
        super(iDialog, SSBundle.getBundle().getString("voucherframe.copy.title"));

        add(iPanel, BorderLayout.CENTER);
        pack();
        iButtonPanel.addOkActionListener(e -> closeDialog(JOptionPane.OK_OPTION));

        iButtonPanel.addCancelActionListener(e -> closeDialog(JOptionPane.CANCEL_OPTION));

        getRootPane().setDefaultButton(iButtonPanel.getOkButton());
    }

    /**
     *
     */
    public JPanel getPanel() {
        return iPanel;
    }

    /**
     * Shows the voucher to change, with the description that applies now. A voucher that is corrected by itself can
     * only be changed with reversed amounts, so the choice is then locked.
     *
     * @param pVoucher the voucher to change
     */
    void setVoucher(SSVoucher pVoucher) {
        iVerificationName.setText(pVoucher.getCurrentDescription());
        if (pVoucher.isCorrectedByItself()) {
            iCopyReverse.setSelected(true);
            iCopyReverse.setEnabled(false);
        }
    }

    /**
     *
     */
    public boolean getCopyInverse() {
        return iCopyReverse.isSelected();
    }

    /**
     *
     * @param iMainFrame
     * @param iVoucher
     */
    public static Boolean showDialog(final SSMainFrame iMainFrame, SSVoucher iVoucher) {
        SSCopyReversedVoucherDialog iDialog = new SSCopyReversedVoucherDialog(iMainFrame);

        iDialog.setVoucher(iVoucher);

        iDialog.setLocationRelativeTo(iMainFrame);

        if (iDialog.showDialog() == JOptionPane.OK_OPTION) {
            return iDialog.getCopyInverse();
        }
        return null;
    }

    @Override
    public String toString() {
        final StringBuilder sb = new StringBuilder();

        sb.append(
                "se.swedsoft.bookkeeping.gui.voucher.dialogs.SSCopyReversedVoucherDialog");
        sb.append("{iButtonPanel=").append(iButtonPanel);
        sb.append(", iCopyReverse=").append(iCopyReverse);
        sb.append(", iPanel=").append(iPanel);
        sb.append(", iVerificationName=").append(iVerificationName);
        sb.append('}');
        return sb.toString();
    }
}

