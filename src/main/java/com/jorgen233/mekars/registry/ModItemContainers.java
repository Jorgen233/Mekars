package com.jorgen233.mekars.registry;

import com.jorgen233.mekars.MekArsMod;
import mekanism.api.functions.ConstantPredicates;
import mekanism.common.attachments.containers.ContainerType;
import mekanism.common.attachments.containers.item.ComponentBackedInventorySlot;
import mekanism.common.attachments.containers.item.ItemSlotsBuilder;
import mekanism.common.registration.impl.BlockRegistryObject;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * 给本模组的机器物品补上 Mek 的「物品容器默认创建器」。
 *
 * <p>Mek 把机器的内容物存成物品组件（{@code mekanism:items} / {@code mekanism:energy}），
 * 并在物品提示里通过 {@code ContainerType} 反查这些组件——反查时它**只认自己注册过的物品**，
 * 找不到就抛 {@code IllegalArgumentException: No known containers for item ...}。
 * 本模组的机器是后加的方块，Mek 没替它们注册，于是只要物品上带了内容物（拆下来的机器、
 * 创造模式中键复制的一摞机器、刚合成的升级产物），鼠标一悬停客户端就会崩。</p>
 *
 * <p>这里在初始化阶段给每台机器物品挂一个通用创建器：槽位数量取本模组最大的机器（终极工厂 65 格）
 * 再留些余量，实际槽数以物品组件里的真实长度为准（{@code createHandlerIfData} 走的是组件长度），
 * 所以这个数字只在物品<b>没有</b>组件时才会被读到。</p>
 */
@EventBusSubscriber(modid = MekArsMod.MODID)
public final class ModItemContainers {

    /** 至少要覆盖本模组格数最多的机器：终极德格米模拟工厂 = 9 罐 + 54 产物 + 魔源 + 电力 = 65。 */
    private static final int MACHINE_SLOT_COUNT = 80;

    private ModItemContainers() {
    }

    @SubscribeEvent
    public static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            register(ModBlocks.SOURCE_GENERATOR.asItem());
            register(ModBlocks.SOURCE_CONVERTER.asItem());
            register(ModBlocks.IMBUEMENT_MACHINE.asItem());
            register(ModBlocks.DRYGMY_SIMULATOR.asItem());
            register(ModBlocks.SOURCE_ENCHANTING_ROOM.asItem());
            for (BlockRegistryObject<?, ?> factory : ModBlocks.getImbuementFactories()) {
                register(factory.asItem());
            }
            for (BlockRegistryObject<?, ?> factory : ModBlocks.getSourceConverterFactories()) {
                register(factory.asItem());
            }
            for (BlockRegistryObject<?, ?> factory : ModBlocks.getDrygmyFactories()) {
                register(factory.asItem());
            }
            for (BlockRegistryObject<?, ?> factory : ModBlocks.getSourceEnchantingFactories()) {
                register(factory.asItem());
            }
        });
    }

    private static void register(Item item) {
        ContainerType.ITEM.addDefaultCreators(null, item, () -> ItemSlotsBuilder.builder()
                .addSlots(MACHINE_SLOT_COUNT, (type, attachedTo, index) -> new ComponentBackedInventorySlot(
                        attachedTo, index, ConstantPredicates.alwaysTrueBi(), ConstantPredicates.alwaysTrueBi(),
                        ConstantPredicates.alwaysTrue()))
                .build());
    }
}