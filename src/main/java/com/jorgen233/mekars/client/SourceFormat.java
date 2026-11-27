package com.jorgen233.mekars.client;

import java.util.Locale;

/**
 * 魔源数值的紧凑显示：{@code 1000 → 1k}、{@code 256000 → 256k}、{@code 2580000 → 2.6M}、
 * {@code 2147483647 → 2.1G}。
 *
 * <p>新生魔艺的魔源动辄上万到上亿，界面上直接铺一串数字会把 tooltip 撑得很长，所以按千进位缩写。
 * 一档只保留一位小数，整数不补 {@code .0}；四舍五入后满一千的会进到下一档（{@code 999999 → 1M}）。</p>
 *
 * <p>只用于界面显示，不参与任何计算；服务端展示（如 JEI）也可以复用。</p>
 */
public final class SourceFormat {

    /** 单位后缀，按进位从大到小匹配。 */
    private static final String[] SUFFIXES = {"k", "M", "G"};
    /** 对应的除数，与 {@link #SUFFIXES} 一一对应。 */
    private static final long[] DIVISORS = {1_000L, 1_000_000L, 1_000_000_000L};

    private SourceFormat() {
    }

    /** 格式化一个魔源数值。 */
    public static String of(int value) {
        return of((long) value);
    }

    /** 格式化一个魔源数值（容量上限会用到接近 {@code int} 上限的量）。 */
    public static String of(long value) {
        if (value <= 0L) {
            return "0";
        }
        if (value < DIVISORS[0]) {
            return Long.toString(value);
        }
        for (int index = SUFFIXES.length - 1; index >= 0; index--) {
            if (value < DIVISORS[index]) {
                continue;
            }
            double scaled = Math.round(value * 10.0D / DIVISORS[index]) / 10.0D;
            if (scaled >= 1_000.0D && index < SUFFIXES.length - 1) {
                // 999,999 这种四舍五入会写成「1000k」，直接进到下一档
                scaled = Math.round(value * 10.0D / DIVISORS[index + 1]) / 10.0D;
                return trim(scaled) + SUFFIXES[index + 1];
            }
            return trim(scaled) + SUFFIXES[index];
        }
        return Long.toString(value);
    }

    /** 整数不补小数位，其余保留一位。 */
    private static String trim(double value) {
        if (value == Math.rint(value)) {
            return Long.toString((long) value);
        }
        return String.format(Locale.ROOT, "%.1f", value);
    }
}