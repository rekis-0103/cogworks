package me.rekis.cogworks.kinetic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RationalTest {

    @Test
    void gcdReductionAndSignNormalization() {
        assertEquals(Rational.of(1, 2), Rational.of(6, 12));
        assertEquals(Rational.of(-1, 2), Rational.of(6, -12));
        assertEquals(Rational.of(1, 2), Rational.of(-6, -12));
        assertEquals(Rational.ZERO, Rational.of(0, 99));
    }

    @Test
    void exactChainedGearRatiosNeverDrift() {
        // Chain 30 alternating *(-2) and *(-1/2) steps -> must return EXACTLY ONE!
        Rational r = Rational.ONE;
        for (int i = 0; i < 30; i++) {
            r = r.mul(Rational.MINUS_TWO).mul(Rational.MINUS_HALF);
        }
        assertEquals(Rational.ONE, r);
        assertEquals(1L, r.numerator());
        assertEquals(1L, r.denominator());
    }

    @Test
    void arithmeticAndClampWorkCorrectly() {
        Rational a = Rational.of(3, 4);
        Rational b = Rational.of(5, 6);
        assertEquals(Rational.of(19, 12), a.add(b));
        assertEquals(Rational.of(-1, 12), a.sub(b));
        assertEquals(Rational.of(5, 8), a.mul(b));
        assertEquals(Rational.of(9, 10), a.div(b));
        assertEquals(Rational.of(256), Rational.of(512).clamp(Rational.of(-256), Rational.of(256)));
    }
}
