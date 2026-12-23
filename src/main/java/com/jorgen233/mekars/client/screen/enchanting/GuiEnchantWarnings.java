package com.jorgen233.mekars.client.screen.enchanting;

import com.jorgen233.mekars.client.warning.FlagWarningTracker;
import com.jorgen233.mekars.machine.enchanting.SourceEnchantingRoomTile;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/**
 * 魔源附魔室的警告内容：把机器同步过来的状态位、以及红石控制条件翻译成人能读的问题列表。
 *
 * <p>Mek 的 {@code WarningType} 是固定枚举、无法扩展，所以要自定义文案就得自己实现
 * {@code IWarningTracker}，再交给 Mek 的 {@code GuiWarningTab} 显示——页签的显隐、
 * 「问题」标题、tooltip 排版仍由 Mek 负责。</p>
 *
 * <p>「黄格空着」和「基座物品还凑不出配方」都算待机，不报警：它们本来就是机器在等料或等玩家摆料。</p>
 */
public class GuiEnchantWarnings extends FlagWarningTracker {

    private static final List<WarningRule> RULES = List.of(
            new WarningRule(SourceEnchantingRoomTile.FLAG_NO_ENERGY, "mekars.status.no_energy"),
            new WarningRule(SourceEnchantingRoomTile.FLAG_MISSING_SOURCE, "mekars.status.missing_source"),
            new WarningRule(SourceEnchantingRoomTile.FLAG_OUTPUT_BLOCKED, "mekars.status.output_blocked"));

    public GuiEnchantWarnings(IntSupplier flags, BooleanSupplier redstoneBlocked) {
        super(flags, redstoneBlocked, RULES);
    }
}
