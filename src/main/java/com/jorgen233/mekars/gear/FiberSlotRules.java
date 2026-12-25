package com.jorgen233.mekars.gear;

import com.hollingsworth.arsnouveau.api.perk.PerkSlot;
import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.registry.ModModules;
import mekanism.api.gear.IModule;
import mekanism.api.gear.IModuleHelper;
import mekanism.common.item.gear.ItemMekaSuitArmor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** MekaSuit 法术纤维槽位的全部纯规则。 */
public final class FiberSlotRules {
    private static final int[] EMPTY_SLOTS = new int[0];
    private static final PerkSlot[] SLOTS_BY_LEVEL = createSlots();

    private FiberSlotRules() {
    }

    private static PerkSlot[] createSlots() {
        PerkSlot[] slots = new PerkSlot[11];
        slots[1] = PerkSlot.ONE;
        slots[2] = PerkSlot.TWO;
        slots[3] = PerkSlot.THREE;
        for (int level = 4; level <= 10; level++) {
            PerkSlot slot = new PerkSlot(
                    ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "fiber_slot_" + level), level);
            PerkSlot.PERK_SLOTS.put(slot.id(), slot);
            slots[level] = slot;
        }
        return slots;
    }

    /** 判断物品是否为 MekaSuit 盔甲。 */
    public static boolean isMekasuit(ItemStack stack) {
        return stack.getItem() instanceof ItemMekaSuitArmor;
    }

    /** 读取某部位已归一化的纤维槽等级（降序，最多 3 个）；非盔甲部位返回空数组。 */
    public static int[] configuredSlots(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> Config.helmetFiberSlots;
            case CHEST -> Config.chestplateFiberSlots;
            case LEGS -> Config.leggingsFiberSlots;
            case FEET -> Config.bootsFiberSlots;
            default -> EMPTY_SLOTS;
        };
    }

    /** 该部位配置是否非空（是否支持纤维）。 */
    public static boolean supportsFibers(ItemStack stack) {
        if (!isMekasuit(stack)) {
            return false;
        }
        ItemMekaSuitArmor armor = (ItemMekaSuitArmor) stack.getItem();
        return configuredSlots(armor.getEquipmentSlot()).length > 0;
    }

    /** 该件盔甲允许安装的纤维强化单元上限（配置最大槽位等级 - 1）。 */
    public static int maxUpgradeUnits(ItemStack stack) {
        if (!isMekasuit(stack)) {
            return 0;
        }
        ItemMekaSuitArmor armor = (ItemMekaSuitArmor) stack.getItem();
        int[] target = configuredSlots(armor.getEquipmentSlot());
        return target.length == 0 ? 0 : Math.max(0, target[0] - 1);
    }

    /** 计算 MekaSuit 当前应显示的纤维槽列表；非 MekaSuit 返回 null 供 Mixin 放行原逻辑。 */
    public static List<PerkSlot> slotsForOrNull(ItemStack stack) {
        if (!isMekasuit(stack)) {
            return null;
        }
        ItemMekaSuitArmor armor = (ItemMekaSuitArmor) stack.getItem();
        int[] target = configuredSlots(armor.getEquipmentSlot());
        if (target.length == 0) {
            return List.of();
        }
        IModule<SpellFiberUnit> spellFiber = IModuleHelper.INSTANCE.getIfEnabled(
                stack, ModModules.SPELL_FIBER_UNIT);
        if (spellFiber == null) {
            return List.of();
        }
        IModule<FiberUpgradeUnit> fiberUpgrade = IModuleHelper.INSTANCE.getIfEnabled(
                stack, ModModules.FIBER_UPGRADE_UNIT);
        int installedUpgrades = fiberUpgrade == null ? 0 : fiberUpgrade.getInstalledCount();
        int effectiveUpgrades = Math.min(installedUpgrades, maxUpgradeUnits(stack));

        List<Integer> levels = new ArrayList<>(target.length);
        for (int level : target) {
            levels.add(Math.min(level, 1 + effectiveUpgrades));
        }
        levels.sort(Collections.reverseOrder());

        List<PerkSlot> result = new ArrayList<>(levels.size());
        for (int level : levels) {
            result.add(SLOTS_BY_LEVEL[Math.max(1, Math.min(10, level))]);
        }
        return result;
    }

    /** 计算 MekaSuit 当前应显示的纤维槽列表；非 MekaSuit 返回空列表。 */
    public static List<PerkSlot> slotsFor(ItemStack stack) {
        List<PerkSlot> slots = slotsForOrNull(stack);
        return slots == null ? List.of() : slots;
    }
}
