package com.jorgen233.mekars.client;

import com.jorgen233.mekars.machine.drygmy.DrygmySimulatorTile;
import mekanism.common.inventory.warning.IWarningTracker;
import mekanism.common.inventory.warning.WarningTracker.WarningType;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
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
 * <p>Mek 的 {@code WarningType} 是固定枚举、无法扩展，所以自己实现 {@link IWarningTracker}，
 * 页签的显隐与排版仍交给 Mek 的 {@code GuiWarningTab}。</p>
 */
public class GuiDrygmyWarnings implements IWarningTracker {

    private static final int PROBLEM_FLAGS = DrygmySimulatorTile.FLAG_NO_ENERGY
            | DrygmySimulatorTile.FLAG_MISSING_SOURCE
            | DrygmySimulatorTile.FLAG_OUTPUT_FULL;

    private final IntSupplier flags;
    private final BooleanSupplier redstoneBlocked;

    public GuiDrygmyWarnings(IntSupplier flags) {
        this(flags, () -> false);
    }

    public GuiDrygmyWarnings(IntSupplier flags, BooleanSupplier redstoneBlocked) {
        this.flags = flags;
        this.redstoneBlocked = redstoneBlocked;
    }

    @Override
    public BooleanSupplier trackWarning(@NotNull WarningType type, @NotNull BooleanSupplier warningSupplier) {
        return warningSupplier;
    }

    @Override
    public boolean hasWarning() {
        return redstoneBlocked.getAsBoolean() || (flags.getAsInt() & PROBLEM_FLAGS) != 0;
    }

    @Override
    public List<Component> getWarnings() {
        int value = flags.getAsInt();
        List<Component> warnings = new ArrayList<>();
        if ((value & DrygmySimulatorTile.FLAG_NO_ENERGY) != 0) {
            warnings.add(Component.translatable("mekars.status.drygmy.no_energy"));
        }
        if ((value & DrygmySimulatorTile.FLAG_MISSING_SOURCE) != 0) {
            warnings.add(Component.translatable("mekars.status.drygmy.missing_source"));
        }
        if ((value & DrygmySimulatorTile.FLAG_OUTPUT_FULL) != 0) {
            warnings.add(Component.translatable("mekars.status.drygmy.output_full"));
        }
        if (redstoneBlocked.getAsBoolean()) {
            warnings.add(Component.translatable("mekars.status.drygmy.redstone"));
        }
        return warnings;
    }

    @Override
    public void clearTrackedWarnings() {
    }
}