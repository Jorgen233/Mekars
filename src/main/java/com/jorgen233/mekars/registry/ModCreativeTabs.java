package com.jorgen233.mekars.registry;

import com.jorgen233.mekars.MekArsMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 创造模式页签注册表。
 *
 * <p>使用模组自己的页签，不往 Mek / Ars 或原版页签里塞东西。</p>
 *
 * <p>发电机条目取自 Mek 注册器产出的方块对象（其 BlockItem 由 {@code BlockDeferredRegister} 自动注册），
 * 灌注机仍取旧的 {@code ModItems}。</p>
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
                    .icon(() -> new ItemStack(ModBlocks.SOURCE_GENERATOR.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModBlocks.SOURCE_GENERATOR.get());
                        output.accept(ModItems.IMBUEMENT_MACHINE.get());
                    })
                    .build());

    private ModCreativeTabs() {
    }
}