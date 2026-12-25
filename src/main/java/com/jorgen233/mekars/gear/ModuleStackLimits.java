package com.jorgen233.mekars.gear;

import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.registry.ModModules;
import mekanism.api.gear.ModuleData;
import mekanism.api.text.EnumColor;
import mekanism.common.MekanismLang;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;

/** 四个魔法升级单元的「可叠加」上限计算（物品栏范围与改动台实际值共用）。 */
public final class ModuleStackLimits {
    private ModuleStackLimits() {
    }

    public static boolean isMekarsModule(ModuleData<?> data) {
        return matches(data, ModModules.MANA_BOOST_UNIT)
                || matches(data, ModModules.MANA_REGEN_UNIT)
                || matches(data, ModModules.SPELL_FIBER_UNIT)
                || matches(data, ModModules.FIBER_UPGRADE_UNIT);
    }

    /** 物品栏范围的下限：没有任何部位能安装时为 0，否则为 1。 */
    public static int minAcrossArmor(ModuleData<?> data) {
        return maxAcrossArmor(data) > 0 ? 1 : 0;
    }

    /** 四件 MekaSuit 中该模块的最大可安装上限。 */
    public static int maxAcrossArmor(ModuleData<?> data) {
        if (matches(data, ModModules.MANA_BOOST_UNIT)) {
            return clampPerPiece(Config.manaBoostMaxPerPiece);
        }
        if (matches(data, ModModules.MANA_REGEN_UNIT)) {
            return clampPerPiece(Config.manaRegenMaxPerPiece);
        }
        if (matches(data, ModModules.SPELL_FIBER_UNIT)) {
            return 1;
        }
        if (matches(data, ModModules.FIBER_UPGRADE_UNIT)) {
            return Math.max(
                    Math.max(maxUpgradeForSlots(Config.helmetFiberSlots),
                            maxUpgradeForSlots(Config.chestplateFiberSlots)),
                    Math.max(maxUpgradeForSlots(Config.leggingsFiberSlots),
                            maxUpgradeForSlots(Config.bootsFiberSlots)));
        }
        return data.getMaxStackSize();
    }

    /** 指定护甲栈的实际每件上限；非本模组模块返回原值。 */
    public static int actualMaxForStack(ModuleData<?> data, ItemStack stack) {
        if (matches(data, ModModules.FIBER_UPGRADE_UNIT)) {
            if (stack != null && FiberSlotRules.isMekasuit(stack)) {
                return FiberSlotRules.maxUpgradeUnits(stack);
            }
            return data.getMaxStackSize();
        }
        if (matches(data, ModModules.MANA_BOOST_UNIT)) {
            return clampPerPiece(Config.manaBoostMaxPerPiece);
        }
        if (matches(data, ModModules.MANA_REGEN_UNIT)) {
            return clampPerPiece(Config.manaRegenMaxPerPiece);
        }
        if (matches(data, ModModules.SPELL_FIBER_UNIT)) {
            return 1;
        }
        return data.getMaxStackSize();
    }

    /**
     * 复用 Mek 的「可叠加」标签生成物品栏显示行。
     *
     * <p>只有纤维强化单元因四件护甲配置可能不同而显示范围；其余模块显示单个当前上限。</p>
     */
    public static Component stackableLine(ModuleData<?> data) {
        if (matches(data, ModModules.FIBER_UPGRADE_UNIT)) {
            int min = minAcrossArmor(data);
            int max = maxAcrossArmor(data);
            String value = min == max ? Integer.toString(max) : min + "~" + max;
            return stackableLine(value);
        }
        return stackableLine(Integer.toString(maxAcrossArmor(data)));
    }

    /** 按指定护甲栈的实际每件上限生成单值「可叠加」行。 */
    public static Component stackableLineForStack(ModuleData<?> data, ItemStack stack) {
        return stackableLine(Integer.toString(actualMaxForStack(data, stack)));
    }

    private static Component stackableLine(String value) {
        return MekanismLang.MODULE_STACKABLE.translateColored(EnumColor.GRAY, EnumColor.AQUA, value);
    }

    private static int clampPerPiece(int value) {
        return Math.max(1, Math.min(8, value));
    }

    private static int maxUpgradeForSlots(int[] slots) {
        return slots.length == 0 ? 0 : Math.max(0, slots[0] - 1);
    }

    private static boolean matches(ModuleData<?> data, DeferredHolder<ModuleData<?>, ?> holder) {
        return holder.isBound() && data == holder.get();
    }
}
