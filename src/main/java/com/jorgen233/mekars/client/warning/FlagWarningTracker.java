package com.jorgen233.mekars.client.warning;

import mekanism.common.inventory.warning.IWarningTracker;
import mekanism.common.inventory.warning.WarningTracker.WarningType;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/**
 * 基于机器状态位与红石条件的通用警告实现。
 *
 * <p>规则按声明顺序逐条检查；红石条件始终排在最后。{@code hasWarning} 每次实时读取状态位与红石条件，
 * 不缓存结果。</p>
 */
public class FlagWarningTracker implements IWarningTracker {

    /** 一条警告规则：状态位掩码与对应的翻译键。 */
    public record WarningRule(int mask, String translationKey) {
    }

    private final IntSupplier flags;
    private final BooleanSupplier redstoneBlocked;
    private final List<WarningRule> rules;
    private final int problemFlags;

    public FlagWarningTracker(IntSupplier flags, BooleanSupplier redstoneBlocked, List<WarningRule> rules) {
        this.flags = flags;
        this.redstoneBlocked = redstoneBlocked;
        this.rules = List.copyOf(rules);
        int mask = 0;
        for (WarningRule rule : this.rules) {
            mask |= rule.mask();
        }
        this.problemFlags = mask;
    }

    @Override
    public BooleanSupplier trackWarning(@NotNull WarningType type, @NotNull BooleanSupplier warningSupplier) {
        // 不使用 Mek 的固定警告类型，原样返回即可
        return warningSupplier;
    }

    @Override
    public boolean hasWarning() {
        return redstoneBlocked.getAsBoolean() || (flags.getAsInt() & problemFlags) != 0;
    }

    @Override
    public List<Component> getWarnings() {
        int value = flags.getAsInt();
        List<Component> warnings = new ArrayList<>();
        for (WarningRule rule : rules) {
            if ((value & rule.mask()) != 0) {
                warnings.add(Component.translatable(rule.translationKey()));
            }
        }
        if (redstoneBlocked.getAsBoolean()) {
            warnings.add(Component.translatable("mekars.status.redstone"));
        }
        return warnings;
    }

    @Override
    public void clearTrackedWarnings() {
        // 没有任何订阅者
    }
}
