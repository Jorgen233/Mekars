package com.jorgen233.mekars.sourcejar;

/**
 * 源罐充满度百分比：方块实体准心提示与物品 tooltip 共用。
 */
public final class SourceJarFullness {

    /** Ars 源罐的充满度翻译键，不能改名。 */
    public static final String FULLNESS_KEY = "ars_nouveau.source_jar.fullness";

    private SourceJarFullness() {
    }

    /** 魔源量占容量的整数百分比；容量非正时为 0，避免除零。 */
    public static int percent(int amount, int capacity) {
        if (capacity <= 0) {
            return 0;
        }
        int clamped = Math.min(Math.max(0, amount), capacity);
        return (int) ((long) clamped * 100L / capacity);
    }
}
