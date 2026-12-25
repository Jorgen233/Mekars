package com.jorgen233.mekars.client;

import com.hollingsworth.arsnouveau.api.util.PerkUtil;
import com.hollingsworth.arsnouveau.common.items.data.ArmorPerkHolder;
import com.jorgen233.mekars.MekArsMod;
import mekanism.common.item.gear.ItemMekaSuitArmor;
import net.minecraft.network.chat.Component;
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
}
