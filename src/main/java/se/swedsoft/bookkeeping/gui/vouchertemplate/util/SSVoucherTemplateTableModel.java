package se.swedsoft.bookkeeping.gui.vouchertemplate.util;


import se.swedsoft.bookkeeping.data.SSVoucherTemplate;
import se.swedsoft.bookkeeping.data.system.SSAccountingContext;
import se.swedsoft.bookkeeping.data.system.SSDB;
import se.swedsoft.bookkeeping.gui.util.SSBundle;
import se.swedsoft.bookkeeping.gui.util.table.model.SSTableColumn;
import se.swedsoft.bookkeeping.gui.util.table.model.SSTableModel;
import se.swedsoft.bookkeeping.util.SSDateUtil;

import java.util.Date;
import java.util.List;


/**
 * Date: 2006-feb-06
 * Time: 10:12:58
 */
public class SSVoucherTemplateTableModel extends SSTableModel<SSVoucherTemplate> {

    /**
     * Default constructor.
     */
    public SSVoucherTemplateTableModel() {
        super(SSAccountingContext.getVoucherTemplates());
    }

    /**
     * Default constructor.
     * @param iVouchers
     */
    public SSVoucherTemplateTableModel(List<SSVoucherTemplate> iVouchers) {
        super(iVouchers);
    }

    /**
     * Returns the type of data in this model.
     *
     * @return The current data type.
     */
    @Override
    public Class<?> getType() {
        return SSVoucherTemplate.class;
    }

    /**
     *
     */
    public static SSVoucherTemplateTableModel getDropDownModel() {
        List<SSVoucherTemplate> iTemplates = new java.util.ArrayList<>(SSAccountingContext.getVoucherTemplates());

        iTemplates.sort(java.util.Comparator.comparing(SSVoucherTemplate::getLocalDateTime,
                java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder())));

        SSVoucherTemplateTableModel iModel = new SSVoucherTemplateTableModel(iTemplates);

        iModel.addColumn(COLUMN_DESCRIPTION);

        return iModel;
    }

    /**
     *  Beskrivning
     */
    public static SSTableColumn<SSVoucherTemplate> COLUMN_DESCRIPTION = new SSTableColumn<>(
            SSBundle.getBundle().getString("vouchertable.column.3")) {
        @Override
        public Object getValue(SSVoucherTemplate iVoucher) {
            return iVoucher.getDescription();
        }

        @Override
        public void setValue(SSVoucherTemplate iVoucher, Object iValue) {}

        @Override
        public Class getColumnClass() {
            return String.class;
        }

        @Override
        public int getDefaultWidth() {
            return 400;
        }
    };

    /**
     *  Date
     */
    public static SSTableColumn<SSVoucherTemplate> COLUMN_DATE = new SSTableColumn<>(
            SSBundle.getBundle().getString("vouchertable.column.2")) {
        @Override
        public Object getValue(SSVoucherTemplate iVoucher) {
            return SSDateUtil.toDate(iVoucher.getLocalDateTime());
        }

        @Override
        public void setValue(SSVoucherTemplate iVoucher, Object iValue) {
            iVoucher.setLocalDateTime(SSDateUtil.toLocalDateTime((Date) iValue));
        }

        @Override
        public Class getColumnClass() {
            return Date.class;
        }

        @Override
        public int getDefaultWidth() {
            return 80;
        }
    };

}
