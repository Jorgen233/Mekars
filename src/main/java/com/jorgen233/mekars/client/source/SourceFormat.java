package com.jorgen233.mekars.client.source;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.math.BigInteger;

/**
 * 魔源数值的紧凑显示：{@code 1000 → 1k}、{@code 256000 → 256k}、{@code 2580000 → 2.6M}、
 * {@code 2147483647 → 2.1G}。
 *
 * <p>新生魔艺的魔源动辄上万到上亿，界面上直接铺一串数字会把 tooltip 撑得很长，所以按千进位缩写。
 * 支持 {@code k、M、G、T、P、E、Z、Y、R、Q} 十档，一档只保留一位小数，整数不补 {@code .0}；
 * 四舍五入后满一千的会进到下一档（{@code 999999 → 1M}）；超过最大档位时退回完整数字。</p>
 *
 * <p>只用于界面显示，不参与任何计算；服务端展示（如 JEI）也可以复用。</p>
 */
public final class SourceFormat {

    /** 单位后缀，按进位从小到大匹配。 */
    private static final String[] SUFFIXES = {"k", "M", "G", "T", "P", "E", "Z", "Y", "R", "Q"};

    /** 对应的除数，与 {@link #SUFFIXES} 一一对应。 */
    private static final BigInteger[] DIVISORS = new BigInteger[SUFFIXES.length];

    private static final BigInteger TEN = BigInteger.TEN;
    private static final BigInteger THOUSAND = BigInteger.valueOf(1_000L);
    private static final BigInteger TEN_THOUSAND = BigInteger.valueOf(10_000L);

    static {
        BigInteger divisor = THOUSAND;
        for (int index = 0; index < SUFFIXES.length; index++) {
            DIVISORS[index] = divisor;
            divisor = divisor.multiply(THOUSAND);
        }
    }

    private SourceFormat() {
    }

    /**
     * 魔源 tooltip 文本：{@code abbreviated} 为 {@code true} 时按 SHIFT 切换缩写 / 精确整数，
     * 为 {@code false}（发电机）时始终显示精确整数。
     */
    public static Component tooltip(int source, int capacity, boolean abbreviated) {
        boolean exact = !abbreviated || Screen.hasShiftDown();
        return Component.translatable("mekars.status.source_value",
                exact ? Integer.toString(source) : of(source),
                exact ? Integer.toString(capacity) : of(capacity));
    }

    /** 格式化一个魔源数值。 */
    public static String of(int value) {
        return of(BigInteger.valueOf(value));
    }

    /** 格式化一个魔源数值（容量上限会用到接近 {@code int} 上限的量）。 */
    public static String of(long value) {
        return of(BigInteger.valueOf(value));
    }

    /** 格式化一个魔源数值（JEI 的真实产量可能超过 {@code int} 甚至 {@code long}）。 */
    public static String of(BigInteger value) {
        if (value == null || value.signum() <= 0) {
            return "0";
        }
        if (value.compareTo(DIVISORS[0]) < 0) {
            return value.toString();
        }

        int index = 0;
        while (index + 1 < DIVISORS.length && value.compareTo(DIVISORS[index + 1]) >= 0) {
            index++;
        }
        if (index == DIVISORS.length - 1 && value.compareTo(DIVISORS[index].multiply(THOUSAND)) >= 0) {
            return value.toString();
        }

        BigInteger tenths = roundedTenths(value, DIVISORS[index]);
        if (tenths.compareTo(TEN_THOUSAND) >= 0) {
            if (index == DIVISORS.length - 1) {
                return value.toString();
            }
            index++;
            tenths = roundedTenths(value, DIVISORS[index]);
        }
        return trim(tenths) + SUFFIXES[index];
    }

    /** 以「一位小数」为单位四舍五入：{@code 1.26M → 126}。 */
    private static BigInteger roundedTenths(BigInteger value, BigInteger divisor) {
        return value.multiply(TEN).add(divisor.shiftRight(1)).divide(divisor);
    }

    /** 整数不补小数位，其余保留一位。 */
    private static String trim(BigInteger tenths) {
        BigInteger whole = tenths.divide(TEN);
        BigInteger fraction = tenths.remainder(TEN);
        if (fraction.signum() == 0) {
            return whole.toString();
        }
        return whole + "." + fraction;
    }
}
