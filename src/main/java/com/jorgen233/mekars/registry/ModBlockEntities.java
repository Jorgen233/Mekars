package com.jorgen233.mekars.registry;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.machine.converter.SourceConverterFactoryTile;
import com.jorgen233.mekars.machine.converter.SourceConverterTile;
import com.jorgen233.mekars.machine.debug.DebugMachineTile;
import com.jorgen233.mekars.machine.imbuement.ImbuementFactoryTile;
import com.jorgen233.mekars.machine.imbuement.ImbuementMachineTile;
import com.jorgen233.mekars.machine.source.SourceGeneratorTile;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.registration.impl.BlockRegistryObject;
import mekanism.common.registration.impl.TileEntityTypeDeferredRegister;
import mekanism.common.registration.impl.TileEntityTypeRegistryObject;
import mekanism.common.tier.FactoryTier;
import mekanism.common.tile.base.TileEntityMekanism;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 方块实体类型注册表。
 *
 * <p>机器走 Mek 的 {@link TileEntityTypeDeferredRegister}：{@code mekBuilder(...)} 会为
 * {@link TileEntityMekanism} 子类自动挂好安全（owner / security）、化学、热、物品、流体、
 * 能量（Mek 的 {@code Capabilities.ENERGY} + NeoForge 能量兼容）以及可选的电脑能力。
 * 因此本模组不再手写能量 / 物品能力注册——重复 provider 会让 NeoForge 抛异常。</p>
 *
 * <p>需要额外能力时用 {@code .withSimple(cap)}（provider 直接把 BE 自身当能力实现，例如配置卡），
 * 或用 {@code .with(cap, provider)} 指定自定义 provider。</p>
 */
public final class ModBlockEntities {

    /** Mek 方块实体类型注册器（机器）。 */
    public static final TileEntityTypeDeferredRegister TYPES = new TileEntityTypeDeferredRegister(MekArsMod.MODID);

    /** 魔源发电机的方块实体类型：{@code mekars:source_generator}。 */
    public static final TileEntityTypeRegistryObject<SourceGeneratorTile> SOURCE_GENERATOR = TYPES
            .mekBuilder(ModBlocks.SOURCE_GENERATOR, SourceGeneratorTile::new)
            .clientTicker(TileEntityMekanism::tickClient)
            .serverTicker(TileEntityMekanism::tickServer)
            // 配置卡复制：TileEntityConfigurableMachine 自身就是能力实现
            .withSimple(Capabilities.CONFIG_CARD)
            .build();

    /** 魔源灌注机的方块实体类型：{@code mekars:imbuement_machine}。 */
    public static final TileEntityTypeRegistryObject<ImbuementMachineTile> IMBUEMENT_MACHINE = TYPES
            .mekBuilder(ModBlocks.IMBUEMENT_MACHINE, ImbuementMachineTile::new)
            .clientTicker(TileEntityMekanism::tickClient)
            .serverTicker(TileEntityMekanism::tickServer)
            .withSimple(Capabilities.CONFIG_CARD)
            .build();

    /** 魔源转化机的方块实体类型：{@code mekars:source_converter}。 */
    public static final TileEntityTypeRegistryObject<SourceConverterTile> SOURCE_CONVERTER = TYPES
            .mekBuilder(ModBlocks.SOURCE_CONVERTER, SourceConverterTile::new)
            .clientTicker(TileEntityMekanism::tickClient)
            .serverTicker(TileEntityMekanism::tickServer)
            .withSimple(Capabilities.CONFIG_CARD)
            .build();

    /** 调试机器的方块实体类型：{@code mekars:debug_machine}。 */
    public static final TileEntityTypeRegistryObject<DebugMachineTile> DEBUG_MACHINE = TYPES
            .mekBuilder(ModBlocks.DEBUG_MACHINE, DebugMachineTile::new)
            .clientTicker(TileEntityMekanism::tickClient)
            .serverTicker(TileEntityMekanism::tickServer)
            .withSimple(Capabilities.CONFIG_CARD)
            .build();

    /**
     * 四档魔源灌注工厂的方块实体类型：{@code mekars:<tier>_imbuement_factory}。
     *
     * <p>四档共用同一个 {@link ImbuementFactoryTile}，等级由方块属性决定，所以这里只是把方块传进去。</p>
     */
    private static final Map<FactoryTier, TileEntityTypeRegistryObject<ImbuementFactoryTile>> IMBUEMENT_FACTORIES = registerImbuementFactories();

    private static Map<FactoryTier, TileEntityTypeRegistryObject<ImbuementFactoryTile>> registerImbuementFactories() {
        Map<FactoryTier, TileEntityTypeRegistryObject<ImbuementFactoryTile>> factories = new EnumMap<>(FactoryTier.class);
        for (FactoryTier tier : FactoryTier.values()) {
            BlockRegistryObject<?, ?> block = ModBlocks.getImbuementFactory(tier);
            factories.put(tier, TYPES.mekBuilder(block, (pos, state) -> new ImbuementFactoryTile(block, pos, state))
                    .clientTicker(TileEntityMekanism::tickClient)
                    .serverTicker(TileEntityMekanism::tickServer)
                    .withSimple(Capabilities.CONFIG_CARD)
                    .build());
        }
        return factories;
    }

    /** 取某一档的工厂方块实体类型。 */
    public static TileEntityTypeRegistryObject<ImbuementFactoryTile> getImbuementFactory(FactoryTier tier) {
        return IMBUEMENT_FACTORIES.get(tier);
    }

    /** 全部四档工厂方块实体类型（按等级顺序）。 */
    public static Iterable<TileEntityTypeRegistryObject<ImbuementFactoryTile>> getImbuementFactories() {
        return IMBUEMENT_FACTORIES.values();
    }

    /**
     * 魔源转化工厂的方块实体类型：目前只放出基础档 {@code mekars:basic_source_converter_factory}。
     *
     * <p>各档共用同一个 {@link SourceConverterFactoryTile}，等级由方块属性决定，所以这里只是把方块传进去。</p>
     */
    private static final Map<FactoryTier, TileEntityTypeRegistryObject<SourceConverterFactoryTile>> SOURCE_CONVERTER_FACTORIES =
            registerSourceConverterFactories();

    private static Map<FactoryTier, TileEntityTypeRegistryObject<SourceConverterFactoryTile>> registerSourceConverterFactories() {
        Map<FactoryTier, TileEntityTypeRegistryObject<SourceConverterFactoryTile>> factories = new EnumMap<>(FactoryTier.class);
        for (FactoryTier tier : List.of(FactoryTier.BASIC)) {
            BlockRegistryObject<?, ?> block = ModBlocks.getSourceConverterFactory(tier);
            factories.put(tier, TYPES.mekBuilder(block, (pos, state) -> new SourceConverterFactoryTile(block, pos, state))
                    .clientTicker(TileEntityMekanism::tickClient)
                    .serverTicker(TileEntityMekanism::tickServer)
                    .withSimple(Capabilities.CONFIG_CARD)
                    .build());
        }
        return factories;
    }

    /** 取某一档的魔源转化工厂方块实体类型。 */
    public static TileEntityTypeRegistryObject<SourceConverterFactoryTile> getSourceConverterFactory(FactoryTier tier) {
        return SOURCE_CONVERTER_FACTORIES.get(tier);
    }

    /** 已放出资源的魔源转化工厂方块实体类型（按等级顺序）。 */
    public static Iterable<TileEntityTypeRegistryObject<SourceConverterFactoryTile>> getSourceConverterFactories() {
        return SOURCE_CONVERTER_FACTORIES.values();
    }

    private ModBlockEntities() {
    }
}