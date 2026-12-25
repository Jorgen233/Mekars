package com.jorgen233.mekars.client;

import com.hollingsworth.arsnouveau.api.util.PerkUtil;
import com.hollingsworth.arsnouveau.common.items.data.ArmorPerkHolder;
import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.gear.FiberSlotRules;
import com.jorgen233.mekars.gear.ModuleStackLimits;
import com.jorgen233.mekars.item.MekarsModuleItem;
import mekanism.api.gear.ModuleData;
import mekanism.client.gui.GuiModificationStation;
import mekanism.common.MekanismLang;
import mekanism.common.item.gear.ItemMekaSuitArmor;
import mekanism.common.tile.TileEntityModificationStation;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.ArrayList;
import java.util.List;

/** 在物品提示中追加 MekaSuit 已装 Ars 纤维与空槽位信息。 */
@EventBusSubscriber(modid = MekArsMod.MODID, value = Dist.CLIENT)
public final class MekasuitFiberTooltipEvents {
    private MekasuitFiberTooltipEvents() {
    }

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof ItemMekaSuitArmor)) {
            return;
        }
        ArmorPerkHolder holder = PerkUtil.getPerkHolder(stack);
        if (holder == null) {
            return;
        }
        List<Component> fiberLines = new ArrayList<>();
        holder.appendPerkTooltip(fiberLines, stack);
        if (fiberLines.isEmpty()) {
            return;
        }
        List<Component> tooltip = event.getToolTip();
        // Mek 的说明行数量会随部位与 Shift 状态变化，这里固定放在物品名之后的最优先位置。
        int insertIndex = Math.min(1, tooltip.size());
        tooltip.addAll(insertIndex, fiberLines);
        // 与后续 Mek 说明行之间留一个空行。
        tooltip.add(insertIndex + fiberLines.size(), Component.empty());
    }

    /** 改动台下方模块槽的模块物品：按当前容器槽护甲显示实际上限单值。 */
    @SubscribeEvent
    public static void onModuleItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof MekarsModuleItem moduleItem)) {
            return;
        }
        if (!(Minecraft.getInstance().screen instanceof GuiModificationStation station)) {
            return;
        }
        if (!(station.getTileEntity() instanceof TileEntityModificationStation tile)) {
            return;
        }
        ItemStack armorStack = tile.containerSlot.getStack();
        if (!FiberSlotRules.isMekasuit(armorStack)) {
            return;
        }
        ModuleData<?> moduleData = moduleItem.getModuleData().value();
        String stackableKey = MekanismLang.MODULE_STACKABLE.getTranslationKey();
        List<Component> tooltip = event.getToolTip();
        for (int i = 0; i < tooltip.size(); i++) {
            Component component = tooltip.get(i);
            if (component.getContents() instanceof TranslatableContents contents
                    && stackableKey.equals(contents.getKey())) {
                tooltip.set(i, ModuleStackLimits.stackableLineForStack(moduleData, armorStack));
                return;
            }
        }
    }
}
