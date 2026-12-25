package com.jorgen233.mekars.item;

import com.jorgen233.mekars.gear.ModuleStackLimits;
import mekanism.api.gear.ModuleData;
import mekanism.common.MekanismLang;
import mekanism.common.item.ItemModule;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.function.Supplier;

/** 本模组的升级单元物品：仅替换 Mek「可叠加」行，显示跨盔甲范围或单值。 */
public class MekarsModuleItem extends ItemModule {
    private static final String STACKABLE_KEY = MekanismLang.MODULE_STACKABLE.getTranslationKey();

    public MekarsModuleItem(Supplier<Holder<ModuleData<?>>> moduleDataSupplier, Properties properties) {
        super(moduleDataSupplier, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip,
            TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        for (int i = 0; i < tooltip.size(); i++) {
            Component component = tooltip.get(i);
            if (component.getContents() instanceof TranslatableContents contents
                    && STACKABLE_KEY.equals(contents.getKey())) {
                tooltip.set(i, ModuleStackLimits.stackableLine(getModuleData().value()));
                return;
            }
        }
    }
}
