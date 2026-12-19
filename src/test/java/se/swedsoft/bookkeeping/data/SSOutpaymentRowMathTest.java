package se.swedsoft.bookkeeping.data;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class SSOutpaymentRowMathTest {

    @Test
    void getLocalValueAppliesCurrencyRate() {
        SSOutpaymentRow iRow = new SSOutpaymentRow();
        iRow.setValue(new BigDecimal("10.00"));
        iRow.setCurrencyRate(new BigDecimal("11.5"));

        assertThat(iRow.getLocalValue().orElseThrow()).isEqualByComparingTo("115.00");
    }

    @Test
    void getLocalValueWithoutRateReturnsValue() {
        SSOutpaymentRow iRow = new SSOutpaymentRow();
        iRow.setValue(new BigDecimal("25.00"));

        assertThat(iRow.getLocalValue().orElseThrow()).isEqualByComparingTo("25.00");
    }

    @Test
    void setLocalValueDividesByCurrencyRate() {
        SSOutpaymentRow iRow = new SSOutpaymentRow();
        iRow.setCurrencyRate(new BigDecimal("10"));
        iRow.setLocalValue(new BigDecimal("100.00"));

        assertThat(iRow.getValue()).isEqualByComparingTo("10.00");
    }

}
