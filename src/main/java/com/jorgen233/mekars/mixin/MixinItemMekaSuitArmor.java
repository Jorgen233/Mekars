package com.jorgen233.mekars.mixin;

import com.jorgen233.mekars.gear.ModuleTooltipDetails;
import mekanism.common.item.gear.ItemMekaSuitArmor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

/** 修正 MekaSuit 按住详情键时已安装模块列表里纤维强化单元的最大数量显示。 */
@Mixin(value = ItemMekaSuitArmor.class, remap = false)
public class MixinItemMekaSuitArmor {
    @Redirect(method = "appendHoverText",
            at = @At(value = "INVOKE",
                    target = "Lmekanism/common/item/gear/ItemMekaSuitArmor;addModuleDetails(Lnet/minecraft/world/item/ItemStack;Ljava/util/List;)V"))
    private void mekars$addModuleDetails(ItemMekaSuitArmor armor, ItemStack stack, List<Component> tooltip) {
        ModuleTooltipDetails.addModuleDetails(stack, tooltip);
    }
}
