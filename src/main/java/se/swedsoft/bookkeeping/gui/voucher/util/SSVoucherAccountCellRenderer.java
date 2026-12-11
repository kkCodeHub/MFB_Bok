package se.swedsoft.bookkeeping.gui.voucher.util;


import se.swedsoft.bookkeeping.data.SSAccount;
import se.swedsoft.bookkeeping.data.SSAutoDist;
import se.swedsoft.bookkeeping.data.system.SSAccountingContext;
import se.swedsoft.bookkeeping.gui.util.table.editors.SSAccountCellRenderer;

import java.awt.Font;


/**
 * Account cell renderer used only in the "Ny verifikation" (voucher) window.
 * Shows the account number in bold if the account has a connected automatic
 * distribution (SSAutoDist).
 */
public class SSVoucherAccountCellRenderer extends SSAccountCellRenderer {

    /**
     *
     * @param value
     */
    @Override
    public void setValue(Object value) {
        super.setValue(value);

        boolean iBold = false;

        if (value instanceof SSAccount) {
            Integer iNumber = ((SSAccount) value).getNumber();

            if (iNumber != null) {
                for (SSAutoDist iAutoDist : SSAccountingContext.getAutoDists()) {
                    if (iNumber.equals(iAutoDist.getNumber())) {
                        iBold = true;
                        break;
                    }
                }
            }
        }

        setFont(getFont().deriveFont(iBold ? Font.BOLD : Font.PLAIN));
    }
}
