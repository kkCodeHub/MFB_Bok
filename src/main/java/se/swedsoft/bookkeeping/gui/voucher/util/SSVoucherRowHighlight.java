package se.swedsoft.bookkeeping.gui.voucher.util;


import se.swedsoft.bookkeeping.data.SSAccount;
import se.swedsoft.bookkeeping.data.SSVoucherRow;


/**
 * Helper used to determine if a {@link SSVoucherRow} is missing a Project or
 * Result unit that is required by the row's connected {@link SSAccount}.
 * <p>
 * The conditions mirror the validation performed in {@link SSVoucherVerifier}
 * so that the voucher table can visually highlight the same rows/cells that
 * would otherwise only be reported as an error message when saving.
 */
public final class SSVoucherRowHighlight {

    private SSVoucherRowHighlight() {
    }

    /**
     * @param pRow The voucher row to check.
     * @return {@code true} if the row's account requires a Project but none is set.
     */
    public static boolean isProjectMissing(SSVoucherRow pRow) {
        if (pRow == null || pRow.isCrossed()) {
            return false;
        }

        SSAccount iAccount = pRow.getAccount();

        return iAccount != null && iAccount.isProjectRequired() && pRow.getProject() == null;
    }

    /**
     * @param pRow The voucher row to check.
     * @return {@code true} if the row's account requires a Result unit but none is set.
     */
    public static boolean isResultUnitMissing(SSVoucherRow pRow) {
        if (pRow == null || pRow.isCrossed()) {
            return false;
        }

        SSAccount iAccount = pRow.getAccount();

        return iAccount != null && iAccount.isResultUnitRequired() && pRow.getResultUnit() == null;
    }
}
