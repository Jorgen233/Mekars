package com.jorgen233.mekars.client;

import com.jorgen233.mekars.machine.imbuement.ImbuementMachineTile;
import mekanism.common.inventory.warning.IWarningTracker;
import mekanism.common.inventory.warning.WarningTracker.WarningType;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/**
 * 灌注类机器的警告内容：把机器同步过来的状态位、以及红石控制条件翻译成人能读的问题列表。
 *
 * <p>Mek 的 {@code WarningType} 是固定枚举、无法扩展，所以要自定义文案就得自己实现
 * {@link IWarningTracker}，再交给 Mek 的 {@code GuiWarningTab} 显示——页签的显隐、
 * 「问题」标题、tooltip 排版仍然由 Mek 负责。</p>
 *
 * <p>红石这一条本来由 Mek 自己的警告页签给出；本模组的界面把那个页签让位给「选择配方」了，
 * 所以在这里一并报出来，玩家看到的仍然是一条完整的停机原因列表。</p>
 */
public class GuiImbuementWarnings implements IWarningTracker {

    /**
     * 会被当作「有问题」的状态位合集。
     *
     * <p>缺主输入不算问题：没有原料本来就是待机，和缺配方一样不该报警；真正的故障是缺电、缺魔源、
     * 输出被堵这类「有活干但干不了」的状态。</p>
     */
    private static final int PROBLEM_FLAGS = ImbuementMachineTile.FLAG_NO_RECIPE
            | ImbuementMachineTile.FLAG_MISSING_PEDESTALS
            | ImbuementMachineTile.FLAG_MISSING_SOURCE
            | ImbuementMachineTile.FLAG_OUTPUT_BLOCKED
            | ImbuementMachineTile.FLAG_NO_ENERGY;

    private final IntSupplier flags;
    private final BooleanSupplier redstoneBlocked;

    public GuiImbuementWarnings(IntSupplier flags) {
        this(flags, () -> false);
    }

    /**
     * @param redstoneBlocked 红石控制条件未满足时返回 {@code true}
     *                        （高电平无信号 / 低电平有信号 / 脉冲无信号）
     */
    public GuiImbuementWarnings(IntSupplier flags, BooleanSupplier redstoneBlocked) {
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
        if ((value & ImbuementMachineTile.FLAG_NO_RECIPE) != 0) {
            warnings.add(Component.translatable("mekars.status.imbuement.no_recipe"));
        }
        if ((value & ImbuementMachineTile.FLAG_MISSING_PEDESTALS) != 0) {
            warnings.add(Component.translatable("mekars.status.imbuement.missing_pedestals"));
        }
        if ((value & ImbuementMachineTile.FLAG_MISSING_SOURCE) != 0) {
            warnings.add(Component.translatable("mekars.status.imbuement.missing_source"));
        }
        if ((value & ImbuementMachineTile.FLAG_NO_ENERGY) != 0) {
            warnings.add(Component.translatable("mekars.status.imbuement.no_energy"));
        }
        if ((value & ImbuementMachineTile.FLAG_OUTPUT_BLOCKED) != 0) {
            warnings.add(Component.translatable("mekars.status.imbuement.output_blocked"));
        }
        if (redstoneBlocked.getAsBoolean()) {
            warnings.add(Component.translatable("mekars.status.imbuement.redstone"));
        }
        return warnings;
    }

    @Override
    public void clearTrackedWarnings() {
        // 没有任何订阅者
    }
}