package com.jorgen233.mekars.registry;

import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import com.jorgen233.mekars.MekArsMod;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/**
 * 第三方能力注册。
 *
 * <p>发电机方块实体不需要在这里注册任何能力：{@code TileEntityTypeDeferredRegister#mekBuilder(...)}
 * 在注册方块实体类型时已经挂好安全、化学、热、物品、流体、能量（Mek 的 {@code Capabilities.ENERGY}
 * 与 NeoForge 能量兼容），重复注册会让 NeoForge 因重复 provider 抛异常。</p>
 *
 * <p>这里只负责 Mek 不管的第三方能力：Ars Nouveau 的魔源能力（灌注机收取魔源）。</p>
 */
@EventBusSubscriber(modid = MekArsMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class ModCapabilities {
    private ModCapabilities() {
    }

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        // ---- 魔源灌注机（仍在旧框架上，随灌注机迁移一起收拢）----
        // 1) FE：耗电机器，接受外部输入；canExtract() 由其覆写的 canExtractEnergy() 返回 false
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.IMBUEMENT_MACHINE.get(),
                (blockEntity, side) -> blockEntity);
        // 2) 物品：10 格固定容器（AE2 / 管道读这个能力）
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.IMBUEMENT_MACHINE.get(),
                (blockEntity, side) -> blockEntity.getInventory());
        // 3) 魔源：Ars 自身的方块能力令牌，方块实体实现 ISourceCap 后直接返回自身
        event.registerBlockEntity(
                CapabilityRegistry.SOURCE_CAPABILITY,
                ModBlockEntities.IMBUEMENT_MACHINE.get(),
                (blockEntity, side) -> blockEntity);
    }
}