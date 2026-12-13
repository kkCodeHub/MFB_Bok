package se.swedsoft.bookkeeping.calc.math;

import org.junit.jupiter.api.Test;
import se.swedsoft.bookkeeping.data.common.SSDefaultAccount;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests the fallback chain used when a product has no account of its own:
 * dokumentets egen flik -> Företagsinställningar -> hårdkodat värde.
 */
class SSDefaultAccountMathTest {

    private static final int HARDCODED_FALLBACK = 3000;

    @Test
    void usesProductAccountWhenPresent() {
        Integer iResolved = SSDefaultAccountMath.resolveAccountNr(
                3010,
                () -> Map.of(SSDefaultAccount.Sales, 3020),
                SSDefaultAccount.Sales,
                () -> 3030,
                HARDCODED_FALLBACK);

        assertThat(iResolved).isEqualTo(3010);
    }

    @Test
    void fallsBackToDocumentDefaultWhenProductHasNoAccount() {
        Integer iResolved = SSDefaultAccountMath.resolveAccountNr(
                null,
                () -> Map.of(SSDefaultAccount.Sales, 3020),
                SSDefaultAccount.Sales,
                () -> 3030,
                HARDCODED_FALLBACK);

        assertThat(iResolved).isEqualTo(3020);
    }

    @Test
    void fallsBackToCompanyDefaultWhenProductAndDocumentHaveNoAccount() {
        Map<SSDefaultAccount, Integer> iDocumentDefaults = new HashMap<>();
        iDocumentDefaults.put(SSDefaultAccount.Sales, null);

        Integer iResolved = SSDefaultAccountMath.resolveAccountNr(
                null,
                () -> iDocumentDefaults,
                SSDefaultAccount.Sales,
                () -> 3030,
                HARDCODED_FALLBACK);

        assertThat(iResolved).isEqualTo(3030);
    }

    @Test
    void fallsBackToHardcodedAccountWhenNothingElseIsConfigured() {
        Integer iResolved = SSDefaultAccountMath.resolveAccountNr(
                null,
                () -> null,
                SSDefaultAccount.Sales,
                () -> null,
                HARDCODED_FALLBACK);

        assertThat(iResolved).isEqualTo(HARDCODED_FALLBACK);
    }

    @Test
    void handlesNullDocumentDefaultsSupplier() {
        Integer iResolved = SSDefaultAccountMath.resolveAccountNr(
                null,
                null,
                SSDefaultAccount.Sales,
                () -> 4000,
                HARDCODED_FALLBACK);

        assertThat(iResolved).isEqualTo(4000);
    }

    @Test
    void handlesNullCompanyAccountSupplier() {
        Integer iResolved = SSDefaultAccountMath.resolveAccountNr(
                null,
                null,
                SSDefaultAccount.Sales,
                null,
                HARDCODED_FALLBACK);

        assertThat(iResolved).isEqualTo(HARDCODED_FALLBACK);
    }

    @Test
    void purchaseAccountFallsBackTo4000() {
        Integer iResolved = SSDefaultAccountMath.resolveAccountNr(
                null,
                () -> null,
                SSDefaultAccount.Purchases,
                () -> null,
                4000);

        assertThat(iResolved).isEqualTo(4000);
    }
}
