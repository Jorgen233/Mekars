package com.jorgen233.mekars.client;

import com.jorgen233.mekars.machine.enchanting.SourceEnchantingRoomTile;
import mekanism.common.inventory.warning.IWarningTracker;
import mekanism.common.inventory.warning.WarningTracker.WarningType;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.interfaces.IRedstoneControl.RedstoneControl;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/**
 * 魔源附魔室的警告内容：把机器同步过来的状态位、以及红石控制条件翻译成人能读的问题列表。
 *
 * <p>Mek 的 {@code WarningType} 是固定枚举、无法扩展，所以要自定义文案就得自己实现
 * {@link IWarningTracker}，再交给 Mek 的 {@code GuiWarningTab} 显示——页签的显隐、
 * 「问题」标题、tooltip 排版仍由 Mek 负责。</p>
 *
 * <p>「黄格空着」和「基座物品还凑不出配方」都算待机，不报警：它们本来就是机器在等料或等玩家摆料。</p>
 */
public class GuiEnchantWarnings implements IWarningTracker {

    /** 会被当作「有问题」的状态位合集。 */
    private static final int PROBLEM_FLAGS = SourceEnchantingRoomTile.FLAG_NO_ENERGY
            | SourceEnchantingRoomTile.FLAG_MISSING_SOURCE
            | SourceEnchantingRoomTile.FLAG_OUTPUT_BLOCKED;

    private final IntSupplier flags;
    private final BooleanSupplier redstoneBlocked;

    public GuiEnchantWarnings(IntSupplier flags, BooleanSupplier redstoneBlocked) {
        this.flags = flags;
        this.redstoneBlocked = redstoneBlocked;
    }

    /**
     * 当前是否处于「红石条件未满足」的状态。
     *
     * <p>判据与 Mek 一致：{@code isRedstoneActivated()} 表示「红石条件已满足、机器可以运行」，
     * 对关闭 / 高电平 / 低电平 / 脉冲分别给出 true / 有信号 / 无信号 / 上升沿。
     * 所以警告 = 控制不是「关闭」且条件未满足；控制模式每帧重新读取，改模式立刻生效。</p>
     */
    public static BooleanSupplier redstoneBlocked(TileEntityMekanism tile) {
        return () -> tile.getControlType() != RedstoneControl.DISABLED && !tile.isRedstoneActivated();
    }

    @Override
    public BooleanSupplier trackWarning(@NotNull WarningType type, @NotNull BooleanSupplier warningSupplier) {
        // 不使用 Mek 的固定警告类型，原样返回即可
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
        if ((value & SourceEnchantingRoomTile.FLAG_NO_ENERGY) != 0) {
            warnings.add(Component.translatable("mekars.status.enchant.no_energy"));
        }
        if ((value & SourceEnchantingRoomTile.FLAG_MISSING_SOURCE) != 0) {
            warnings.add(Component.translatable("mekars.status.enchant.missing_source"));
        }
        if ((value & SourceEnchantingRoomTile.FLAG_OUTPUT_BLOCKED) != 0) {
            warnings.add(Component.translatable("mekars.status.enchant.output_blocked"));
        }
        if (redstoneBlocked.getAsBoolean()) {
            warnings.add(Component.translatable("mekars.status.enchant.redstone"));
        }
        return warnings;
    }

    @Override
    public void clearTrackedWarnings() {
        // 没有任何订阅者
    }
}