package com.jorgen233.mekars.util;

/**
 * 魔源容量等数值的饱和换算：超过 {@link Integer#MAX_VALUE} 时夹到上限。
 */
public final class SaturatedMath {

    private SaturatedMath() {
    }

    /** {@code base * factor}，超过 int 上限时饱和到 {@link Integer#MAX_VALUE}。 */
    public static int saturatedScale(int base, int factor) {
        long value = (long) base * factor;
        return value > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) value;
    }

    /** {@code base << bits}，超过 int 上限时饱和到 {@link Integer#MAX_VALUE}。 */
    public static int saturatedShift(int base, int bits) {
        long value = (long) base << bits;
        return value > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) value;
    }
}
