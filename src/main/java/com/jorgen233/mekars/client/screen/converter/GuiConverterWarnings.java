package com.jorgen233.mekars.client.screen.converter;

import com.jorgen233.mekars.client.warning.FlagWarningTracker;
import com.jorgen233.mekars.machine.converter.SourceConverterTile;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/**
 * 魔源提炼类机器的警告内容：把机器同步过来的状态位、以及红石控制条件翻译成问题列表。
 *
 * <p>Mek 的 {@code WarningType} 是固定枚举、无法扩展，所以自己实现 {@code IWarningTracker}，
 * 再交给 Mek 的 {@code GuiWarningTab} 显示——页签显隐、「问题」标题与 tooltip 排版仍由 Mek 负责。</p>
 *
 * <p>缺料不算问题：没有可转化的物品本来就是待机。真正的故障是「有料但干不了」与红石条件未满足。</p>
 */
public class GuiConverterWarnings extends FlagWarningTracker {

    private static final List<WarningRule> RULES = List.of(
            // 魔源缓存装不下 = Mek 语义的「输出空间不足」，直接沿用 Mek 自己的文案（含项目符号前缀）
            new WarningRule(SourceConverterTile.FLAG_SOURCE_FULL, "gui.mekanism.issues.no_space"),
            new WarningRule(SourceConverterTile.FLAG_NO_ENERGY, "mekars.status.no_energy"));

    /**
     * @param redstoneBlocked 红石控制条件未满足时返回 {@code true}
     *                        （高电平无信号 / 低电平有信号 / 脉冲无信号）
     */
    public GuiConverterWarnings(IntSupplier flags, BooleanSupplier redstoneBlocked) {
        super(flags, redstoneBlocked, RULES);
    }
}
