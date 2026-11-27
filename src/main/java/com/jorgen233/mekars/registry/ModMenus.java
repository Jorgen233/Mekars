package com.jorgen233.mekars.registry;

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
import com.jorgen233.mekars.menu.DrygmySimulatorContainer;
import com.jorgen233.mekars.menu.DrygmySimulatorFactoryContainer;
import com.jorgen233.mekars.menu.ImbuementFactoryContainer;
import com.jorgen233.mekars.menu.ImbuementMachineContainer;
import com.jorgen233.mekars.menu.SourceConverterContainer;
import com.jorgen233.mekars.menu.SourceConverterFactoryContainer;
import com.jorgen233.mekars.menu.SourceEnchantingFactoryContainer;
import com.jorgen233.mekars.menu.SourceEnchantingRoomContainer;
import com.jorgen233.mekars.menu.SourceGeneratorContainer;
import mekanism.common.registration.impl.ContainerTypeDeferredRegister;
import mekanism.common.registration.impl.ContainerTypeRegistryObject;
import mekanism.common.tier.FactoryTier;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;

/**
 * 容器（菜单）类型注册表。
 *
 * <p>机器走 Mek 的 {@link ContainerTypeDeferredRegister}：容器 id、屏幕注册用的 {@code MenuType}
 * 与 GUI 标题打包在一起，{@code Machine} 的 {@code withGui} 直接引用本类常量，右键时由
 * {@code BlockTile} → {@code tile.openGui(player)} 自动打开。</p>
 */
public final class ModMenus {

    /** Mek 容器类型注册器。 */
    public static final ContainerTypeDeferredRegister CONTAINERS = new ContainerTypeDeferredRegister(MekArsMod.MODID);

    /** 魔源发电机的容器类型：{@code mekars:source_generator}。 */
    public static final ContainerTypeRegistryObject<SourceGeneratorContainer> SOURCE_GENERATOR =
            CONTAINERS.register("source_generator", SourceGeneratorTile.class, SourceGeneratorContainer::new);

    /** 魔源灌注机的容器类型：{@code mekars:imbuement_machine}。 */
    public static final ContainerTypeRegistryObject<ImbuementMachineContainer> IMBUEMENT_MACHINE =
            CONTAINERS.register("imbuement_machine", ImbuementMachineTile.class, ImbuementMachineContainer::new);

    /** 魔源转化机的容器类型：{@code mekars:source_converter}。 */
    public static final ContainerTypeRegistryObject<SourceConverterContainer> SOURCE_CONVERTER =
            CONTAINERS.register("source_converter", SourceConverterTile.class, SourceConverterContainer::new);


    /** 德格米模拟仓的容器类型：{@code mekars:drygmy_simulator}。 */
    public static final ContainerTypeRegistryObject<DrygmySimulatorContainer> DRYGMY_SIMULATOR =
            CONTAINERS.register("drygmy_simulator", DrygmySimulatorTile.class, DrygmySimulatorContainer::new);

    /** 魔源附魔室的容器类型：{@code mekars:source_enchanting_room}。 */
    public static final ContainerTypeRegistryObject<SourceEnchantingRoomContainer> SOURCE_ENCHANTING_ROOM =
            CONTAINERS.register("source_enchanting_room", SourceEnchantingRoomTile.class,
                    SourceEnchantingRoomContainer::new);

    /**
     * 魔源附魔工厂的容器类型：{@code mekars:<tier>_source_enchanting_factory}。
     *
     * <p>按 {@link ModBlockTypes#SOURCE_ENCHANTING_FACTORY_TIERS} 注册，容器本身四档共用。</p>
     */
    private static final Map<FactoryTier, ContainerTypeRegistryObject<SourceEnchantingFactoryContainer>>
            SOURCE_ENCHANTING_FACTORIES = registerSourceEnchantingFactories();

    private static Map<FactoryTier, ContainerTypeRegistryObject<SourceEnchantingFactoryContainer>>
    registerSourceEnchantingFactories() {
        Map<FactoryTier, ContainerTypeRegistryObject<SourceEnchantingFactoryContainer>> factories =
                new EnumMap<>(FactoryTier.class);
        for (FactoryTier tier : ModBlockTypes.SOURCE_ENCHANTING_FACTORY_TIERS) {
            factories.put(tier, CONTAINERS.register(
                    tier.getBaseTier().getLowerName() + "_source_enchanting_factory",
                    SourceEnchantingFactoryTile.class, SourceEnchantingFactoryContainer::new));
        }
        return factories;
    }

    /** 某一档的附魔工厂容器类型；未接入的档位返回 {@code null}。 */
    @Nullable
    public static ContainerTypeRegistryObject<SourceEnchantingFactoryContainer> getSourceEnchantingFactory(
            FactoryTier tier) {
        return SOURCE_ENCHANTING_FACTORIES.get(tier);
    }

    /** 已接入的全部附魔工厂容器类型（客户端注册屏幕按它遍历）。 */
    public static Collection<ContainerTypeRegistryObject<SourceEnchantingFactoryContainer>>
    getSourceEnchantingFactories() {
        return SOURCE_ENCHANTING_FACTORIES.values();
    }

    /**
     * 四档魔源灌注工厂的容器类型：{@code mekars:<tier>_imbuement_factory}。
     *
     * <p>四个容器类型共用一个容器类，容器在构造时按方块实体的等级挑对应类型。</p>
     */
    private static final Map<FactoryTier, ContainerTypeRegistryObject<ImbuementFactoryContainer>> IMBUEMENT_FACTORIES =
            registerImbuementFactories();

    private static Map<FactoryTier, ContainerTypeRegistryObject<ImbuementFactoryContainer>> registerImbuementFactories() {
        Map<FactoryTier, ContainerTypeRegistryObject<ImbuementFactoryContainer>> factories = new EnumMap<>(FactoryTier.class);
        for (FactoryTier tier : FactoryTier.values()) {
            factories.put(tier, CONTAINERS.register(tier.getBaseTier().getLowerName() + "_imbuement_factory",
                    ImbuementFactoryTile.class, ImbuementFactoryContainer::new));
        }
        return factories;
    }

    /** 取某一档的工厂容器类型（容器构造时用）。 */
    public static ContainerTypeRegistryObject<ImbuementFactoryContainer> getImbuementFactory(FactoryTier tier) {
        return IMBUEMENT_FACTORIES.get(tier);
    }

    /** 全部四档工厂容器类型（按等级顺序，注册屏幕用）。 */
    public static Iterable<ContainerTypeRegistryObject<ImbuementFactoryContainer>> getImbuementFactories() {
        return IMBUEMENT_FACTORIES.values();
    }

    /**
     * 四档魔源转化工厂的容器类型：{@code mekars:<tier>_source_converter_factory}。
     *
     * <p>各档共用一个容器类，容器在构造时按方块实体的等级挑对应类型。</p>
     */
    private static final Map<FactoryTier, ContainerTypeRegistryObject<SourceConverterFactoryContainer>> SOURCE_CONVERTER_FACTORIES =
            registerSourceConverterFactories();

    private static Map<FactoryTier, ContainerTypeRegistryObject<SourceConverterFactoryContainer>> registerSourceConverterFactories() {
        Map<FactoryTier, ContainerTypeRegistryObject<SourceConverterFactoryContainer>> factories = new EnumMap<>(FactoryTier.class);
        for (FactoryTier tier : FactoryTier.values()) {
            factories.put(tier, CONTAINERS.register(tier.getBaseTier().getLowerName() + "_source_converter_factory",
                    SourceConverterFactoryTile.class, SourceConverterFactoryContainer::new));
        }
        return factories;
    }

    /** 取某一档的魔源转化工厂容器类型（容器构造时用）。 */
    public static ContainerTypeRegistryObject<SourceConverterFactoryContainer> getSourceConverterFactory(FactoryTier tier) {
        return SOURCE_CONVERTER_FACTORIES.get(tier);
    }

    /** 四档魔源转化工厂容器类型（按等级顺序，注册屏幕用）。 */
    public static Iterable<ContainerTypeRegistryObject<SourceConverterFactoryContainer>> getSourceConverterFactories() {
        return SOURCE_CONVERTER_FACTORIES.values();
    }

    /**
     * 德格米模拟工厂的容器类型：{@code mekars:<tier>_drygmy_simulator_factory}。
     *
     * <p>各档共用一个容器类，容器在构造时按方块实体的等级挑对应类型；档位列表见
     * {@link ModBlockTypes#DRYGMY_FACTORY_TIERS}（当前只有基础档）。</p>
     */
    private static final Map<FactoryTier, ContainerTypeRegistryObject<DrygmySimulatorFactoryContainer>> DRYGMY_FACTORIES =
            registerDrygmyFactories();

    private static Map<FactoryTier, ContainerTypeRegistryObject<DrygmySimulatorFactoryContainer>> registerDrygmyFactories() {
        Map<FactoryTier, ContainerTypeRegistryObject<DrygmySimulatorFactoryContainer>> factories = new EnumMap<>(FactoryTier.class);
        for (FactoryTier tier : ModBlockTypes.DRYGMY_FACTORY_TIERS) {
            factories.put(tier, CONTAINERS.register(tier.getBaseTier().getLowerName() + "_drygmy_simulator_factory",
                    DrygmySimulatorFactoryTile.class, DrygmySimulatorFactoryContainer::new));
        }
        return factories;
    }

    /** 取某一档的德格米模拟工厂容器类型（容器构造时用）。 */
    public static ContainerTypeRegistryObject<DrygmySimulatorFactoryContainer> getDrygmyFactory(FactoryTier tier) {
        return DRYGMY_FACTORIES.get(tier);
    }

    /** 已实装档位的德格米模拟工厂容器类型（按等级顺序，注册屏幕用）。 */
    public static Iterable<ContainerTypeRegistryObject<DrygmySimulatorFactoryContainer>> getDrygmyFactories() {
        return DRYGMY_FACTORIES.values();
    }

    private ModMenus() {
    }
}