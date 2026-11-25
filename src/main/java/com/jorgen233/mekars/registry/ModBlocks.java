package com.jorgen233.mekars.registry;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.block.ItemBlockImbuementFactory;
import com.jorgen233.mekars.block.MekarsMachineBlock;
import mekanism.common.registration.impl.BlockDeferredRegister;
import mekanism.common.registration.impl.BlockRegistryObject;
import mekanism.common.tier.FactoryTier;
import net.minecraft.world.level.material.MapColor;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 方块注册表。
 *
 * <p>机器方块走 Mek 的 {@link BlockDeferredRegister}：它同时注册 {@code Block} 与带 Mek 数据组件的
 * {@code BlockItem}，所以机器方块不手写 BlockItem，破坏后重新放置能保留侧配置、弹出设置与内容物
 * （内容物由战利品表的 {@code copy_components} 保留）。</p>
 *
 * <p>硬度 / 抗爆 / 挖掘等级与 {@code active} 属性由 Mek 的 {@code BlockTile} / {@code Machine} 属性提供。</p>
 */
public final class ModBlocks {

    /** Mek 方块注册器（同时持有 Block 与 Item 两个 DeferredRegister）。 */
    public static final BlockDeferredRegister MACHINES = new BlockDeferredRegister(MekArsMod.MODID);

    /** 魔源发电机方块：{@code mekars:source_generator}。 */
    public static final BlockRegistryObject<?, ?> SOURCE_GENERATOR = MACHINES.registerDetails(
            "source_generator",
            () -> new MekarsMachineBlock<>(ModBlockTypes.SOURCE_GENERATOR_TYPE, props -> props.mapColor(MapColor.METAL)));

    /** 魔源灌注机方块：{@code mekars:imbuement_machine}。 */
    public static final BlockRegistryObject<?, ?> IMBUEMENT_MACHINE = MACHINES.registerDetails(
            "imbuement_machine",
            () -> new MekarsMachineBlock<>(ModBlockTypes.IMBUEMENT_MACHINE_TYPE, props -> props.mapColor(MapColor.METAL)));

    /** 魔源转化机方块：{@code mekars:source_converter}。 */
    public static final BlockRegistryObject<?, ?> SOURCE_CONVERTER = MACHINES.registerDetails(
            "source_converter",
            () -> new MekarsMachineBlock<>(ModBlockTypes.SOURCE_CONVERTER_TYPE, props -> props.mapColor(MapColor.METAL)));

    /** 调试机器方块：{@code mekars:debug_machine}。 */
    public static final BlockRegistryObject<?, ?> DEBUG_MACHINE = MACHINES.registerDetails(
            "debug_machine",
            () -> new MekarsMachineBlock<>(ModBlockTypes.DEBUG_MACHINE_TYPE, props -> props.mapColor(MapColor.METAL)));

    /**
     * 四档魔源灌注工厂方块：{@code mekars:<tier>_imbuement_factory}。
     *
     * <p>方块物品用 {@link ItemBlockImbuementFactory}，物品名按等级着色。</p>
     */
    private static final Map<FactoryTier, BlockRegistryObject<?, ?>> IMBUEMENT_FACTORIES = registerImbuementFactories();

    private static Map<FactoryTier, BlockRegistryObject<?, ?>> registerImbuementFactories() {
        Map<FactoryTier, BlockRegistryObject<?, ?>> factories = new EnumMap<>(FactoryTier.class);
        for (FactoryTier tier : FactoryTier.values()) {
            factories.put(tier, MACHINES.register(
                    tier.getBaseTier().getLowerName() + "_imbuement_factory",
                    () -> new MekarsMachineBlock<>(ModBlockTypes.getImbuementFactoryType(tier), props -> props.mapColor(MapColor.METAL)),
                    ItemBlockImbuementFactory::new));
        }
        return factories;
    }

    /** 取某一档的魔源灌注工厂方块。 */
    public static BlockRegistryObject<?, ?> getImbuementFactory(FactoryTier tier) {
        return IMBUEMENT_FACTORIES.get(tier);
    }

    /** 全部四档工厂方块（按等级顺序）。 */
    public static Iterable<BlockRegistryObject<?, ?>> getImbuementFactories() {
        return IMBUEMENT_FACTORIES.values();
    }

    /**
     * 目前放出资源的魔源转化工厂档位。
     *
     * <p>先只放基础档 {@code mekars:basic_source_converter_factory}，其余三档的方块、方块实体与资源
     * 随档位一起补上。</p>
     */
    private static final List<FactoryTier> SOURCE_CONVERTER_FACTORY_TIERS = List.of(FactoryTier.BASIC);

    /**
     * 魔源转化工厂方块：{@code mekars:<tier>_source_converter_factory}。
     *
     * <p>方块物品用 {@link ItemBlockImbuementFactory}，物品名按等级着色。</p>
     */
    private static final Map<FactoryTier, BlockRegistryObject<?, ?>> SOURCE_CONVERTER_FACTORIES =
            registerSourceConverterFactories();

    private static Map<FactoryTier, BlockRegistryObject<?, ?>> registerSourceConverterFactories() {
        Map<FactoryTier, BlockRegistryObject<?, ?>> factories = new EnumMap<>(FactoryTier.class);
        for (FactoryTier tier : SOURCE_CONVERTER_FACTORY_TIERS) {
            factories.put(tier, MACHINES.register(
                    tier.getBaseTier().getLowerName() + "_source_converter_factory",
                    () -> new MekarsMachineBlock<>(ModBlockTypes.getSourceConverterFactoryType(tier), props -> props.mapColor(MapColor.METAL)),
                    ItemBlockImbuementFactory::new));
        }
        return factories;
    }

    /** 取某一档的魔源转化工厂方块。 */
    public static BlockRegistryObject<?, ?> getSourceConverterFactory(FactoryTier tier) {
        return SOURCE_CONVERTER_FACTORIES.get(tier);
    }

    /** 已放出资源的魔源转化工厂方块（按等级顺序）。 */
    public static Iterable<BlockRegistryObject<?, ?>> getSourceConverterFactories() {
        return SOURCE_CONVERTER_FACTORIES.values();
    }

    private ModBlocks() {
    }
}