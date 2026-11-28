package com.jorgen233.mekars.client;

import com.jorgen233.mekars.machine.converter.SourceConverterTile;
import mekanism.common.inventory.warning.IWarningTracker;
import mekanism.common.inventory.warning.WarningTracker.WarningType;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/**
 * 魔源提炼类机器的警告内容：把机器同步过来的状态位、以及红石控制条件翻译成问题列表。
 *
 * <p>Mek 的 {@code WarningType} 是固定枚举、无法扩展，所以自己实现 {@link IWarningTracker}，
 * 再交给 Mek 的 {@code GuiWarningTab} 显示——页签显隐、「问题」标题与 tooltip 排版仍由 Mek 负责。</p>
 *
 * <p>缺料不算问题：没有可转化的物品本来就是待机。真正的故障是「有料但干不了」与红石条件未满足。</p>
 */
public class GuiConverterWarnings implements IWarningTracker {

    /**
     * 会被当作「有问题」的状态位合集。
     */
    private static final int PROBLEM_FLAGS = SourceConverterTile.FLAG_SOURCE_FULL
            | SourceConverterTile.FLAG_NO_ENERGY;

    private final IntSupplier flags;
    private final BooleanSupplier redstoneBlocked;

    /**
     * @param redstoneBlocked 红石控制条件未满足时返回 {@code true}
     *                        （高电平无信号 / 低电平有信号 / 脉冲无信号）
     */
    public GuiConverterWarnings(IntSupplier flags, BooleanSupplier redstoneBlocked) {
        this.flags = flags;
        this.redstoneBlocked = redstoneBlocked;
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
        if ((value & SourceConverterTile.FLAG_SOURCE_FULL) != 0) {
            // 魔源缓存装不下 = Mek 语义的「输出空间不足」，直接沿用 Mek 自己的文案（含项目符号前缀）
            warnings.add(Component.translatable("gui.mekanism.issues.no_space"));
        }
        if ((value & SourceConverterTile.FLAG_NO_ENERGY) != 0) {
            warnings.add(Component.translatable("mekars.status.conversion.no_energy"));
        }
        if (redstoneBlocked.getAsBoolean()) {
            warnings.add(Component.translatable("mekars.status.conversion.redstone"));
        }
        return warnings;
    }

    @Override
    public void clearTrackedWarnings() {
        // 没有任何订阅者
    }
}