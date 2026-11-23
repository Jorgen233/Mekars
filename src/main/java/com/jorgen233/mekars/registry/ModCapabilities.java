package com.jorgen233.mekars.registry;

import com.jorgen233.mekars.MekArsMod;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/**
 * 能力注册。
 *
 * <p>把 NeoForge 的 {@link Capabilities.EnergyStorage#BLOCK} 挂到魔源发电机的方块实体上：
 * 方块实体自己实现 {@code IEnergyStorage}，所以 provider 直接返回自身 {@code (be, side) -> be}。
 * Mek 的通用线缆通过 {@code ForgeEnergyCompat} 读写这个能力（PLAN §4）。</p>
 */
@EventBusSubscriber(modid = MekArsMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class ModCapabilities {
    private ModCapabilities() {
    }

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.SOURCE_GENERATOR.get(),
                (blockEntity, side) -> blockEntity);
    }
}