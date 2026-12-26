package se.swedsoft.bookkeeping.gui.customer;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SSCustomerDialogTest {

    @Test
    void newCustomerHidesUnitPriceOnDeliveryNoteByDefault() {
        assertThat(SSCustomerDialog.createNewCustomer().getHideUnitprice()).isTrue();
    }
}
