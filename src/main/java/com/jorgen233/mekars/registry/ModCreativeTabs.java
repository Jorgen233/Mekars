package com.jorgen233.mekars.registry;

import com.jorgen233.mekars.MekArsMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 创造模式页签注册表。
 *
 * <p>使用模组自己的页签（PLAN §5.4），不往 Mek/Ars 或原版页签里塞东西。</p>
 */
public final class ModCreativeTabs {
    /** 页签注册表。 */
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MekArsMod.MODID);

    /** 独立页签：mekars:mekars，标题键 itemGroup.mekars，图标为魔源发电机。 */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MEKARS = CREATIVE_MODE_TABS.register(
            "mekars",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.mekars"))
                    .icon(() -> ModItems.SOURCE_GENERATOR.get().getDefaultInstance())
                    .displayItems((parameters, output) -> output.accept(ModItems.SOURCE_GENERATOR.get()))
                    .build());

    private ModCreativeTabs() {
    }
}