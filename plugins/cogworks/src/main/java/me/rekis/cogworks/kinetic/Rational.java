package me.rekis.cogworks.kinetic;

import java.math.BigInteger;

/**
 * Immutable exact rational number (numerator / denominator, denominator > 0, GCD-reduced).
 * Eliminates floating-point drift across long chained gear ratios and loop conflict checks.
 */
public final class Rational implements Comparable<Rational> {

    public static final Rational ZERO = new Rational(0L, 1L);
    public static final Rational ONE = new Rational(1L, 1L);
    public static final Rational MINUS_ONE = new Rational(-1L, 1L);
    public static final Rational TWO = new Rational(2L, 1L);
    public static final Rational MINUS_TWO = new Rational(-2L, 1L);
    public static final Rational HALF = new Rational(1L, 2L);
    public static final Rational MINUS_HALF = new Rational(-1L, 2L);

    private final long num;
    private final long den;

    private Rational(long num, long den) {
        this.num = num;
        this.den = den;
    }

    public static Rational of(long integer) {
        if (integer == 0L) return ZERO;
        if (integer == 1L) return ONE;
        if (integer == -1L) return MINUS_ONE;
        return new Rational(integer, 1L);
    }

    public static Rational of(long numerator, long denominator) {
        if (denominator == 0L) {
            throw new ArithmeticException("Denominator cannot be zero");
        }
        if (numerator == 0L) {
            return ZERO;
        }
        if (denominator < 0L) {
            numerator = Math.negateExact(numerator);
            denominator = Math.negateExact(denominator);
        }
        long g = gcd(Math.abs(numerator), denominator);
        long n = numerator / g;
        long d = denominator / g;
        if (n == 1L && d == 1L) return ONE;
        if (n == -1L && d == 1L) return MINUS_ONE;
        return new Rational(n, d);
    }

    public long numerator() {
        return num;
    }

    public long denominator() {
        return den;
    }

    public boolean isZero() {
        return num == 0L;
    }

    public int signum() {
        return Long.signum(num);
    }

    public Rational negate() {
        if (num == 0L) return ZERO;
        return new Rational(Math.negateExact(num), den);
    }

    public Rational abs() {
        return num < 0L ? negate() : this;
    }

    public Rational add(Rational other) {
        if (this.num == 0L) return other;
        if (other.num == 0L) return this;
        BigInteger n = BigInteger.valueOf(this.num).multiply(BigInteger.valueOf(other.den))
                .add(BigInteger.valueOf(other.num).multiply(BigInteger.valueOf(this.den)));
        BigInteger d = BigInteger.valueOf(this.den).multiply(BigInteger.valueOf(other.den));
        return fromBigInteger(n, d);
    }

    public Rational sub(Rational other) {
        return add(other.negate());
    }

    public Rational mul(Rational other) {
        if (this.num == 0L || other.num == 0L) return ZERO;
        if (this.equals(ONE)) return other;
        if (other.equals(ONE)) return this;
        BigInteger n = BigInteger.valueOf(this.num).multiply(BigInteger.valueOf(other.num));
        BigInteger d = BigInteger.valueOf(this.den).multiply(BigInteger.valueOf(other.den));
        return fromBigInteger(n, d);
    }

    public Rational div(Rational other) {
        if (other.num == 0L) {
            throw new ArithmeticException("Division by zero Rational");
        }
        if (this.num == 0L) return ZERO;
        BigInteger n = BigInteger.valueOf(this.num).multiply(BigInteger.valueOf(other.den));
        BigInteger d = BigInteger.valueOf(this.den).multiply(BigInteger.valueOf(other.num));
        return fromBigInteger(n, d);
    }

    public Rational clamp(Rational min, Rational max) {
        if (this.compareTo(min) < 0) return min;
        if (this.compareTo(max) > 0) return max;
        return this;
    }

    public double toDouble() {
        return (double) num / (double) den;
    }

    public float toFloat() {
        return (float) toDouble();
    }

    public long roundToLong() {
        return Math.round(toDouble());
    }

    public String toDisplayString() {
        if (den == 1L) {
            return Long.toString(num);
        }
        return String.format("%.2f", toDouble());
    }

    @Override
    public int compareTo(Rational other) {
        BigInteger left = BigInteger.valueOf(this.num).multiply(BigInteger.valueOf(other.den));
        BigInteger right = BigInteger.valueOf(other.num).multiply(BigInteger.valueOf(this.den));
        return left.compareTo(right);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof Rational other)) return false;
        return this.num == other.num && this.den == other.den;
    }

    @Override
    public int hashCode() {
        return Long.hashCode(num) * 31 + Long.hashCode(den);
    }

    @Override
    public String toString() {
        return den == 1L ? Long.toString(num) : (num + "/" + den);
    }

    private static Rational fromBigInteger(BigInteger n, BigInteger d) {
        if (n.signum() == 0) return ZERO;
        if (d.signum() < 0) {
            n = n.negate();
            d = d.negate();
        }
        BigInteger g = n.abs().gcd(d);
        n = n.divide(g);
        d = d.divide(g);
        return new Rational(n.longValueExact(), d.longValueExact());
    }

    private static long gcd(long a, long b) {
        while (b != 0L) {
            long t = a % b;
            a = b;
            b = t;
        }
        return a == 0L ? 1L : a;
    }
}
