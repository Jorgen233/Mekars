package com.jorgen233.mekars.registry;

import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.machine.converter.SourceConverterFactoryTile;
import com.jorgen233.mekars.machine.converter.SourceConverterTile;
import com.jorgen233.mekars.machine.drygmy.DrygmySimulatorFactoryTile;
import com.jorgen233.mekars.machine.drygmy.DrygmySimulatorTile;
import com.jorgen233.mekars.machine.enchanting.SourceEnchantingFactoryTile;
import com.jorgen233.mekars.machine.enchanting.SourceEnchantingRoomTile;
import com.jorgen233.mekars.machine.imbuement.ImbuementFactoryTile;
import com.jorgen233.mekars.machine.imbuement.ImbuementMachineTile;
import com.jorgen233.mekars.machine.source.SourceGeneratorTile;
import com.jorgen233.mekars.relay.RelayKind;
import com.jorgen233.mekars.relay.RelayTier;
import com.jorgen233.mekars.sourcejar.SourceJarTier;
import com.jorgen233.mekars.sourcepipe.SourcePipeTile;
import com.jorgen233.mekars.sourcepipe.SourcePipeTier;
import mekanism.common.registration.impl.TileEntityTypeRegistryObject;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/**
 * 第三方能力注册。
 *
 * <p>两台机器的 FE 与物品能力都不在这里注册：{@code TileEntityTypeDeferredRegister#mekBuilder(...)}
 * 在注册方块实体类型时已经挂好安全、化学、热、物品、流体、能量，重复注册会让 NeoForge 因重复
 * provider 抛异常。</p>
 *
 * <p>这里只负责 Mek 不管的第三方能力：Ars Nouveau 的魔源能力。中继器 / ArsEng 的 ME 源导出都通过
 * 这个能力令牌灌源；发电机只收不放，且只对无方向查询暴露。</p>
 */
@EventBusSubscriber(modid = MekArsMod.MODID)
public final class ModCapabilities {
    private ModCapabilities() {
    }

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        // 魔源：Ars 自身的方块能力令牌。灌注机按侧配置逐面返回能力（面设为「无」时为 null），
        // 其余机器没有六面配置，直接返回自身
        event.registerBlockEntity(
                CapabilityRegistry.SOURCE_CAPABILITY,
                ModBlockEntities.IMBUEMENT_MACHINE.get(),
                ImbuementMachineTile::getSourceCapForSide);
        // 四档工厂同样吃魔源：支配之杖 / 中继器 / ArsEng 都要能认出它们；六面配置的判定与灌注机一致
        for (TileEntityTypeRegistryObject<ImbuementFactoryTile> factory : ModBlockEntities.getImbuementFactories()) {
            event.registerBlockEntity(
                    CapabilityRegistry.SOURCE_CAPABILITY,
                    factory.get(),
                    ImbuementFactoryTile::getSourceCapForSide);
        }
        event.registerBlockEntity(
                CapabilityRegistry.SOURCE_CAPABILITY,
                ModBlockEntities.SOURCE_GENERATOR.get(),
                SourceGeneratorTile::getSourceCapForSide);
        // 德格米模拟仓同样吃魔源：六面按「接收 / 无」判定
        event.registerBlockEntity(
                CapabilityRegistry.SOURCE_CAPABILITY,
                ModBlockEntities.DRYGMY_SIMULATOR.get(),
                DrygmySimulatorTile::getSourceCapForSide);
        // 德格米模拟工厂各档同样吃魔源（支配之杖 / 中继器 / ArsEng 都要能认出它们）
        for (TileEntityTypeRegistryObject<DrygmySimulatorFactoryTile> factory : ModBlockEntities.getDrygmyFactories()) {
            event.registerBlockEntity(
                    CapabilityRegistry.SOURCE_CAPABILITY,
                    factory.get(),
                    DrygmySimulatorFactoryTile::getSourceCapForSide);
        }
        // 魔源提炼机是产出方：六面按「输出 / 无」返回能力，不带方向的查询一律放行（中继器照旧能抽）
        event.registerBlockEntity(
                CapabilityRegistry.SOURCE_CAPABILITY,
                ModBlockEntities.SOURCE_CONVERTER.get(),
                SourceConverterTile::getSourceCapForSide);
        // 魔源提炼工厂同样是产出方，各档注册方式一致
        for (TileEntityTypeRegistryObject<SourceConverterFactoryTile> factory : ModBlockEntities.getSourceConverterFactories()) {
            event.registerBlockEntity(
                    CapabilityRegistry.SOURCE_CAPABILITY,
                    factory.get(),
                    SourceConverterFactoryTile::getSourceCapForSide);
        }
        // 魔源附魔室吃魔源：六面按「接收 / 无」判定，支配之杖 / 中继器可灌源
        event.registerBlockEntity(
                CapabilityRegistry.SOURCE_CAPABILITY,
                ModBlockEntities.SOURCE_ENCHANTING_ROOM.get(),
                SourceEnchantingRoomTile::getSourceCapForSide);
        // 四档附魔工厂同样吃魔源：六面判定与单机一致（漏注册会让外部源输入直接失效）
        for (TileEntityTypeRegistryObject<SourceEnchantingFactoryTile> factory : ModBlockEntities.getSourceEnchantingFactories()) {
            event.registerBlockEntity(
                    CapabilityRegistry.SOURCE_CAPABILITY,
                    factory.get(),
                    SourceEnchantingFactoryTile::getSourceCapForSide);
        }
        // 四档魔源罐：与 Ars 源罐一致，任意面都返回自身的 SourceStorage（中继器 / ArsEng 可直接收发）
        for (SourceJarTier tier : SourceJarTier.values()) {
            event.registerBlockEntity(
                    CapabilityRegistry.SOURCE_CAPABILITY,
                    ModBlockEntities.sourceJar(tier),
                    (tile, side) -> tile.getSourceStorage());
        }
        // 五类魔源中转器：任意面返回自身的 SourceStorage，支配之杖 / 其他中转器 / ArsEng 都能连上
        for (RelayKind kind : RelayKind.values()) {
            for (RelayTier tier : RelayTier.values()) {
                event.registerBlockEntity(
                        CapabilityRegistry.SOURCE_CAPABILITY,
                        ModBlockEntities.relay(kind, tier),
                        (tile, side) -> tile.getSourceStorage());
            }
        }
        // 四档魔源管道：按面返回绑定侧的能力；面关闭或红石激活时为 null
        for (SourcePipeTier tier : SourcePipeTier.values()) {
            event.registerBlockEntity(
                    CapabilityRegistry.SOURCE_CAPABILITY,
                    ModBlockEntities.sourcePipe(tier).get(),
                    SourcePipeTile::getSourceCapForSide);
        }
    }
}
