package com.jorgen233.mekars.gear;

import mekanism.api.gear.IModule;
import mekanism.api.gear.IModuleHelper;
import mekanism.api.gear.ModuleData;
import mekanism.api.text.EnumColor;
import mekanism.api.text.TextComponentUtil;
import mekanism.common.MekanismLang;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** MekaSuit 按住详情键时显示已安装模块列表，纤维强化单元按当前护甲上限显示分数。 */
public final class ModuleTooltipDetails {
    private ModuleTooltipDetails() {
    }

    public static void addModuleDetails(ItemStack stack, List<Component> tooltip) {
        for (IModule<?> module : IModuleHelper.INSTANCE.getAllModules(stack)) {
            ModuleData<?> data = module.getUntypedData();
            if (module.getInstalledCount() > 1) {
                int max = ModuleStackLimits.isMekarsModule(data)
                        ? ModuleStackLimits.actualMaxForStack(data, stack)
                        : data.getMaxStackSize();
                MutableComponent fraction = MekanismLang.GENERIC_FRACTION.translate(
                        module.getInstalledCount(), max);
                tooltip.add(MekanismLang.GENERIC_WITH_PARENTHESIS.translateColored(
                        EnumColor.GRAY, data, fraction));
            } else {
                tooltip.add(TextComponentUtil.build(EnumColor.GRAY, data));
            }
        }
    }
}
