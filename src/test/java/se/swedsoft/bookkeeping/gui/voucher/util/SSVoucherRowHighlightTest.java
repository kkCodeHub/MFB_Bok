package se.swedsoft.bookkeeping.gui.voucher.util;

import org.junit.jupiter.api.Test;
import se.swedsoft.bookkeeping.data.SSAccount;
import se.swedsoft.bookkeeping.data.SSNewProject;
import se.swedsoft.bookkeeping.data.SSNewResultUnit;
import se.swedsoft.bookkeeping.data.SSVoucherRow;

import static org.assertj.core.api.Assertions.assertThat;

class SSVoucherRowHighlightTest {

    @Test
    void projectMissingWhenAccountRequiresItButNoneSet() {
        SSAccount account = new SSAccount();
        account.setProjectRequired(true);

        SSVoucherRow row = new SSVoucherRow();
        row.setAccount(account);

        assertThat(SSVoucherRowHighlight.isProjectMissing(row)).isTrue();
    }

    @Test
    void projectNotMissingWhenSet() {
        SSAccount account = new SSAccount();
        account.setProjectRequired(true);

        SSVoucherRow row = new SSVoucherRow();
        row.setAccount(account);
        row.setProject(new SSNewProject());

        assertThat(SSVoucherRowHighlight.isProjectMissing(row)).isFalse();
    }

    @Test
    void projectNotMissingWhenNotRequired() {
        SSAccount account = new SSAccount();
        account.setProjectRequired(false);

        SSVoucherRow row = new SSVoucherRow();
        row.setAccount(account);

        assertThat(SSVoucherRowHighlight.isProjectMissing(row)).isFalse();
    }

    @Test
    void projectNotMissingWhenRowCrossed() {
        SSAccount account = new SSAccount();
        account.setProjectRequired(true);

        SSVoucherRow row = new SSVoucherRow();
        row.setAccount(account);
        row.setCrossed("sign");

        assertThat(SSVoucherRowHighlight.isProjectMissing(row)).isFalse();
    }

    @Test
    void resultUnitMissingWhenAccountRequiresItButNoneSet() {
        SSAccount account = new SSAccount();
        account.setResultUnitRequired(true);

        SSVoucherRow row = new SSVoucherRow();
        row.setAccount(account);

        assertThat(SSVoucherRowHighlight.isResultUnitMissing(row)).isTrue();
    }

    @Test
    void resultUnitNotMissingWhenSet() {
        SSAccount account = new SSAccount();
        account.setResultUnitRequired(true);

        SSVoucherRow row = new SSVoucherRow();
        row.setAccount(account);
        row.setResultUnit(new SSNewResultUnit());

        assertThat(SSVoucherRowHighlight.isResultUnitMissing(row)).isFalse();
    }

    @Test
    void resultUnitNotMissingWhenNotRequired() {
        SSAccount account = new SSAccount();
        account.setResultUnitRequired(false);

        SSVoucherRow row = new SSVoucherRow();
        row.setAccount(account);

        assertThat(SSVoucherRowHighlight.isResultUnitMissing(row)).isFalse();
    }

    @Test
    void resultUnitNotMissingWhenRowCrossed() {
        SSAccount account = new SSAccount();
        account.setResultUnitRequired(true);

        SSVoucherRow row = new SSVoucherRow();
        row.setAccount(account);
        row.setCrossed("sign");

        assertThat(SSVoucherRowHighlight.isResultUnitMissing(row)).isFalse();
    }

    @Test
    void neitherMissingWhenAccountIsNull() {
        SSVoucherRow row = new SSVoucherRow();

        assertThat(SSVoucherRowHighlight.isProjectMissing(row)).isFalse();
        assertThat(SSVoucherRowHighlight.isResultUnitMissing(row)).isFalse();
    }
}
