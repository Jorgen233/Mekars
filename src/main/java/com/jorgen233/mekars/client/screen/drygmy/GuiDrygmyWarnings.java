package com.jorgen233.mekars.client.screen.drygmy;

import com.jorgen233.mekars.client.warning.FlagWarningTracker;
import com.jorgen233.mekars.machine.drygmy.DrygmySimulatorTile;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/**
 * 德格米模拟仓的警告内容。
 *
 * <p>只报三类「有活干但干不了」的故障：缺电、缺魔源、输出槽已满（后者是状态位：输出格一直满就一直挂，
 * 清空即消失）。空罐、黑名单生物罐与「本周期没有可产物品」都<b>不进</b>这张列表
 * （见 {@code docs/德格米模拟仓.md} §3.2 的告警分层）。</p>
 *
 * <p>Mek 的 {@code WarningType} 是固定枚举、无法扩展，所以自己实现 {@code IWarningTracker}，
 * 页签的显隐与排版仍交给 Mek 的 {@code GuiWarningTab}。</p>
 */
public class GuiDrygmyWarnings extends FlagWarningTracker {

    private static final List<WarningRule> RULES = List.of(
            new WarningRule(DrygmySimulatorTile.FLAG_NO_ENERGY, "mekars.status.no_energy"),
            new WarningRule(DrygmySimulatorTile.FLAG_MISSING_SOURCE, "mekars.status.missing_source"),
            new WarningRule(DrygmySimulatorTile.FLAG_OUTPUT_FULL, "mekars.status.drygmy.output_full"));

    public GuiDrygmyWarnings(IntSupplier flags) {
        this(flags, () -> false);
    }

    public GuiDrygmyWarnings(IntSupplier flags, BooleanSupplier redstoneBlocked) {
        super(flags, redstoneBlocked, RULES);
    }
}
