package com.jorgen233.mekars.machine.converter;

import java.math.BigInteger;

/**
 * 魔源提炼机数值的公共换算：精确值夹紧到机器可用的 {@code int}，以及不会溢出的缓存余量判断。
 */
public final class ConverterSourceMath {

    private static final BigInteger INT_MAX = BigInteger.valueOf(Integer.MAX_VALUE);

    private ConverterSourceMath() {
    }

    /** 把非负精确值夹紧到 {@code [0, Integer.MAX_VALUE]}。 */
    public static int clampToInt(BigInteger value) {
        if (value.signum() <= 0) {
            return 0;
        }
        if (value.compareTo(INT_MAX) > 0) {
            return Integer.MAX_VALUE;
        }
        return value.intValue();
    }

    /** 当前缓存能否整件装下这笔魔源；{@code amount <= 0} 视为装不下。 */
    public static boolean fits(int current, int amount, int capacity) {
        return amount > 0 && current <= capacity - amount;
    }

    /** 把一笔魔源加进缓存并夹到容量上限，避免 {@code current + amount} 溢出。 */
    public static int addClamped(int current, int amount, int capacity) {
        long sum = (long) current + Math.max(0, amount);
        return (int) Math.min(capacity, sum);
    }
}
