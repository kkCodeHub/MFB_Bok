package se.swedsoft.bookkeeping.gui.voucher.util;


import se.swedsoft.bookkeeping.calc.math.SSVoucherMath;
import se.swedsoft.bookkeeping.data.SSVoucher;
import se.swedsoft.bookkeeping.data.SSVoucherRow;
import se.swedsoft.bookkeeping.gui.util.SSBundle;

import javax.swing.*;
import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.ResourceBundle;


/**
 * Tests if a voucher is isValid
 * Date: 2006-feb-06
 * Time: 09:27:58
 */
public class SSVoucherVerifier  implements PropertyChangeListener, TableModelListener, ActionListener {

    private static ResourceBundle bundle = SSBundle.getBundle();

    public interface OnUpdate {
        void update(boolean valid, String Error);
    }

    private SSVoucher iVoucher;

    private List<JComponent> iComponents;

    private boolean iValid;

    private String iError;

    private OnUpdate iOnUpdate;

    private boolean iReversedCorrection;

    private boolean iReadOnly;

    // The voucher before its description and date are changed, or null if not in that mode
    private SSVoucher iOriginal;

    private boolean iChanged;

    /**
     *
     * @param pComponents
     */
    public SSVoucherVerifier(JComponent... pComponents) {
        iVoucher = null;
        iComponents = new LinkedList<>();
        iError = null;
        iOnUpdate = null;
        iValid = false;

        iComponents.addAll(Arrays.asList(pComponents));
    }

    /**
     *
     * @param pVoucher
     * @param pComponents
     */
    public SSVoucherVerifier(SSVoucher pVoucher, JComponent... pComponents) {
        iVoucher = pVoucher;
        iComponents = new LinkedList<>();
        iError = null;
        iOnUpdate = null;

        iComponents.addAll(Arrays.asList(pComponents));
    }

    /**
     *
     * @param pVoucher
     */
    public void setVoucher(SSVoucher pVoucher) {
        iVoucher = pVoucher;
    }

    /**
     * Sets if the voucher is a reversed copy of the voucher it corrects. All rows must then have an edited date and
     * a signature, but no project or result unit, since the rows are locked to those of the corrected voucher.
     *
     * @param pReversedCorrection true for a reversed correction voucher
     */
    public void setReversedCorrection(boolean pReversedCorrection) {
        iReversedCorrection = pReversedCorrection;
    }

    /**
     * Sets if the voucher is only shown. It is then never valid for registration, and no error is given.
     *
     * @param pReadOnly true to only show the voucher
     */
    public void setReadOnly(boolean pReadOnly) {
        iReadOnly = pReadOnly;
    }

    /**
     * Verifies only the description and date, since the rows are locked. The voucher becomes valid when one of them
     * is changed, and stays valid if the change is taken back so that the user can be told that nothing has changed.
     *
     * @param pOriginal the voucher before the change
     */
    public void setOriginal(SSVoucher pOriginal) {
        iOriginal = pOriginal;
        iChanged = false;
    }

    /**
     * Tells that the user has started to change the description or date, see {@link #setOriginal(SSVoucher)}.
     */
    public void setChanged() {
        iChanged = true;
        update();
    }

    /**
     *
     * @param e
     */
    public void tableChanged(TableModelEvent e) {
        update();
    }

    /**
     *
     * @param evt
     */
    public void propertyChange(PropertyChangeEvent evt) {
        update();
    }

    /**
     *
     * @param e
     */
    public void actionPerformed(ActionEvent e) {
        update();
    }

    /**
     *
     * @return If the voucher is isValid
     */
    private boolean validate() {
        iError = null;

        if (iReadOnly) {
            return false;
        }

        if (iOriginal != null && !iVoucher.hasSameDescriptionAndDate(iOriginal)) {
            iChanged = true;
        }

        String description = iVoucher.getDescription();

        if (description == null || description.length() == 0) {
            // Verifikationen saknar beskrivning.
            iError = bundle.getString("voucherframe.error.1");
            return false;
        }

        if (iOriginal != null) {
            return iChanged;
        }

        if (iVoucher.getRows().isEmpty()) {
            // Verifikationen saknar rader.
            iError = bundle.getString("voucherframe.error.2");
            return false;
        }

        for (SSVoucherRow iRow : iVoucher.getRows()) {

            if (iRow.isCrossed()) {
                if (iRow.getEditedSignature() == null) {
                    // Tillagd rad saknar signatur.
                    iError = bundle.getString("voucherframe.error.7");
                    return false;
                }
                continue;
            }

            if (iRow.getAccount() == null) {
                // Raden saknar konto.
                iError = bundle.getString("voucherframe.error.3");
                return false;
            }

            if (iRow.getDebet() == null && iRow.getCredit() == null/* || (iRow.getDebet() != null && iRow.getDebet().signum() == 0) || (iRow.getCredit() != null && iRow.getCredit().signum() == 0)*/) {
                // Raden saknar debit eller credit.
                iError = bundle.getString("voucherframe.error.4");
                return false;
            }

            if (iReversedCorrection) {
                if (iRow.getEditedDateTime() == null || iRow.getEditedSignature() == null
                        || iRow.getEditedSignature().isBlank()) {
                    // Raden saknar datum eller signatur.
                    iError = bundle.getString("voucherframe.error.11");
                    return false;
                }
                continue;
            }

            if (iRow.getAccount().isProjectRequired() && iRow.getProject() == null) {
                iError = bundle.getString("voucherframe.error.9");
                return false;
            }

            if (iRow.getAccount().isResultUnitRequired() && iRow.getResultUnit() == null) {
                iError = bundle.getString("voucherframe.error.10");
                return false;
            }

            if (iRow.isAdded() && iRow.getEditedSignature() == null) {
                // Tillagd rad saknar signatur.
                iError = bundle.getString("voucherframe.error.5");
                return false;
            }
        }
        BigDecimal iDebetSum = SSVoucherMath.getDebetSum(iVoucher);
        BigDecimal iCreditSum = SSVoucherMath.getCreditSum(iVoucher);

        if (iDebetSum.subtract(iCreditSum).setScale(2, RoundingMode.HALF_UP).signum() != 0) {
            // Verifikationens differans är inte noll.
            iError = bundle.getString("voucherframe.error.6");
            return false;
        }

        if (iDebetSum.setScale(2, RoundingMode.HALF_UP).signum() == 0) {
            // Omslutningen är noll
            for (SSVoucherRow iRow : iVoucher.getRows()) {
                if (!iRow.isCrossed()) {
                    iError = bundle.getString("voucherframe.error.8");
                    return false;
                }
            }
        }

        return true;
    }

    /**
     *
     */
    public void update() {
        if (iVoucher == null) {
            return;
        }

        iValid = validate();

        if (iOnUpdate != null) {
            iOnUpdate.update(iValid, iError);
        }

        setComponentsEnabled(iValid);
    }

    /**
     *
     * @param enabled
     */
    private void setComponentsEnabled(boolean enabled) {
        for (JComponent iComponent: iComponents) {
            iComponent.setEnabled(enabled);
        }

    }

    /**
     *
     */
    public boolean isValid() {
        return iValid;
    }

    /**
     *
     */
    public String getError() {
        return iError;
    }

    /**
     *
     * @param pOnUpdate
     */
    public void setOnUpdate(OnUpdate pOnUpdate) {
        iOnUpdate = pOnUpdate;
    }

    @Override
    public String toString() {
        final StringBuilder sb = new StringBuilder();

        sb.append("se.swedsoft.bookkeeping.gui.voucher.util.SSVoucherVerifier");
        sb.append("{iComponents=").append(iComponents);
        sb.append(", iError='").append(iError).append('\'');
        sb.append(", iOnUpdate=").append(iOnUpdate);
        sb.append(", iValid=").append(iValid);
        sb.append(", iVoucher=").append(iVoucher);
        sb.append('}');
        return sb.toString();
    }
}
