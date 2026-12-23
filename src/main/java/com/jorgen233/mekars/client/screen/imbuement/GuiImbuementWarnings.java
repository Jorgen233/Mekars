package com.jorgen233.mekars.client.screen.imbuement;

import com.jorgen233.mekars.client.warning.FlagWarningTracker;
import com.jorgen233.mekars.machine.imbuement.ImbuementMachineTile;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/**
 * 灌注类机器的警告内容：把机器同步过来的状态位、以及红石控制条件翻译成人能读的问题列表。
 *
 * <p>Mek 的 {@code WarningType} 是固定枚举、无法扩展，所以要自定义文案就得自己实现
 * {@code IWarningTracker}，再交给 Mek 的 {@code GuiWarningTab} 显示——页签的显隐、
 * 「问题」标题、tooltip 排版仍然由 Mek 负责。</p>
 *
 * <p>红石这一条本来由 Mek 自己的警告页签给出；本模组的界面把那个页签让位给「选择配方」了，
 * 所以在这里一并报出来，玩家看到的仍然是一条完整的停机原因列表。</p>
 */
public class GuiImbuementWarnings extends FlagWarningTracker {

    /**
     * 会被当作「有问题」的状态位与文案。
     *
     * <p>缺主输入不算问题：没有原料本来就是待机，和缺配方一样不该报警；真正的故障是缺电、缺魔源、
     * 输出被堵这类「有活干但干不了」的状态。</p>
     */
    private static final List<WarningRule> RULES = List.of(
            new WarningRule(ImbuementMachineTile.FLAG_NO_RECIPE, "mekars.status.imbuement.no_recipe"),
            new WarningRule(ImbuementMachineTile.FLAG_MISSING_PEDESTALS, "mekars.status.imbuement.missing_pedestals"),
            new WarningRule(ImbuementMachineTile.FLAG_MISSING_SOURCE, "mekars.status.missing_source"),
            new WarningRule(ImbuementMachineTile.FLAG_NO_ENERGY, "mekars.status.no_energy"),
            new WarningRule(ImbuementMachineTile.FLAG_OUTPUT_BLOCKED, "mekars.status.output_blocked"));

    public GuiImbuementWarnings(IntSupplier flags) {
        this(flags, () -> false);
    }

    /**
     * @param redstoneBlocked 红石控制条件未满足时返回 {@code true}
     *                        （高电平无信号 / 低电平有信号 / 脉冲无信号）
     */
    public GuiImbuementWarnings(IntSupplier flags, BooleanSupplier redstoneBlocked) {
        super(flags, redstoneBlocked, RULES);
    }
}
