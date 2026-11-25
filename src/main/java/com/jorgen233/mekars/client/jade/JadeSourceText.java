package com.jorgen233.mekars.client.jade;

import java.util.Locale;

/**
 * Jade 面板里魔源数值的文本规则：小于 1,000 直接显示整数，否则按 k 显示并保留一位小数
 * （如 {@code 1.5k / 40.0k}）。魔源罐与中转器共用同一套规则。
 */
final class JadeSourceText {

    static String format(int value) {
        if (value < 1000) {
            return Integer.toString(value);
        }
        return String.format(Locale.ROOT, "%.1fk", value / 1000.0D);
    }

    private JadeSourceText() {
    }
}