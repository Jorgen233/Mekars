package com.jorgen233.mekars.registry;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.relay.MekarsRelayBlock;
import com.jorgen233.mekars.relay.MekarsRelayItem;
import com.jorgen233.mekars.relay.RelayKind;
import com.jorgen233.mekars.sourcejar.MekarsSourceJarBlock;
import com.jorgen233.mekars.sourcejar.MekarsSourceJarItem;
import mekanism.common.registration.impl.BlockRegistryObject;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 创造模式页签注册表。
 *
 * <p>使用模组自己的页签，不往 Mek / Ars 或原版页签里塞东西。
 * 各机器都取 Mek 注册器产出的方块对象（BlockItem 由 {@code BlockDeferredRegister} 自动注册）。</p>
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
                        output.accept(ModBlocks.SOURCE_CONVERTER.get());
                        output.accept(ModBlocks.IMBUEMENT_MACHINE.get());
                        output.accept(ModBlocks.DRYGMY_SIMULATOR.get());
                        output.accept(ModBlocks.SOURCE_ENCHANTING_ROOM.get());
                        // 德格米模拟工厂（已实装档位，按等级顺序）
                        for (BlockRegistryObject<?, ?> factory : ModBlocks.getDrygmyFactories()) {
                            output.accept(factory.get());
                        }
                        // 四档工厂按等级顺序排列
                        for (BlockRegistryObject<?, ?> factory : ModBlocks.getImbuementFactories()) {
                            output.accept(factory.get());
                        }
                        for (BlockRegistryObject<?, ?> factory : ModBlocks.getSourceConverterFactories()) {
                            output.accept(factory.get());
                        }
                        // 已实装的附魔工厂档位
                        for (BlockRegistryObject<?, ?> factory : ModBlocks.getSourceEnchantingFactories()) {
                            output.accept(factory.get());
                        }
                        // 四档魔源罐按等级顺序排列
                        for (BlockRegistryObject<MekarsSourceJarBlock, MekarsSourceJarItem> jar : ModBlocks.getSourceJars()) {
                            output.accept(jar);
                        }
                        // 五类魔源中转器：按类别分组，每组四档按等级顺序
                        for (RelayKind kind : RelayKind.values()) {
                            for (BlockRegistryObject<MekarsRelayBlock, MekarsRelayItem> relay : ModBlocks.getRelays(kind)) {
                                output.accept(relay);
                            }
                        }
                        // 四档魔源管道按等级顺序排列
                        for (BlockRegistryObject<?, ?> pipe : ModBlocks.getSourcePipes()) {
                            output.accept(pipe);
                        }
                        // 富集魔源宝石（材料，由 Mek 富集配方产出）
                        output.accept(ModItems.ENRICHED_SOURCE_GEM.get());
                    })
                    .build());

    private ModCreativeTabs() {
    }
}
