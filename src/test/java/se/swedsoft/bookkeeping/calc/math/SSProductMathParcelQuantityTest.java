package se.swedsoft.bookkeeping.calc.math;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SSProductMathParcelQuantityTest {

    @Test
    void oneComponentTimesOneParcelGivesOneUnit() {
        assertThat(SSProductMath.parcelQuantity(10, 10)).isEqualTo(10);
    }

    @Test
    void twoComponentsTimesThreeParcelsGivesSixUnits() {
        assertThat(SSProductMath.parcelQuantity(20, 30)).isEqualTo(60);
    }

    @Test
    void decimalQuantitiesAreRoundedHalfUpToTenths() {
        assertThat(SSProductMath.parcelQuantity(25, 25)).isEqualTo(63);
    }

    @Test
    void nullQuantityGivesZero() {
        assertThat(SSProductMath.parcelQuantity(null, 10)).isZero();
        assertThat(SSProductMath.parcelQuantity(10, null)).isZero();
    }
}
