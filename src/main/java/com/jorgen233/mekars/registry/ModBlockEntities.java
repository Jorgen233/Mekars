package com.jorgen233.mekars.registry;

import com.hollingsworth.arsnouveau.common.block.tile.RelayTile;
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
import com.jorgen233.mekars.sourcejar.MekarsSourceJarTile;
import com.jorgen233.mekars.sourcejar.SourceJarTier;
import com.jorgen233.mekars.sourcepipe.SourcePipeTile;
import com.jorgen233.mekars.sourcepipe.SourcePipeTier;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.registration.impl.BlockRegistryObject;
import mekanism.common.registration.impl.TileEntityTypeDeferredRegister;
import mekanism.common.registration.impl.TileEntityTypeRegistryObject;
import mekanism.common.tier.FactoryTier;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.transmitter.TileEntityTransmitter;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.EnumMap;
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

    /** 四档魔源管道的方块实体类型：{@code mekars:<tier>_source_pipe}。 */
    private static final Map<SourcePipeTier, TileEntityTypeRegistryObject<SourcePipeTile>> SOURCE_PIPES =
            registerSourcePipes();

    private static Map<SourcePipeTier, TileEntityTypeRegistryObject<SourcePipeTile>> registerSourcePipes() {
        Map<SourcePipeTier, TileEntityTypeRegistryObject<SourcePipeTile>> pipes = new EnumMap<>(SourcePipeTier.class);
        for (SourcePipeTier tier : SourcePipeTier.values()) {
            BlockRegistryObject<?, ?> block = ModBlocks.getSourcePipe(tier);
            pipes.put(tier, TYPES.<SourcePipeTile>builder(block,
                            (pos, state) -> new SourcePipeTile(block, pos, state))
                    .serverTicker(TileEntityTransmitter::tickServer)
                    .withSimple(Capabilities.ALLOY_INTERACTION)
                    .with(Capabilities.CONFIGURABLE, TileEntityTransmitter.CONFIGURABLE_PROVIDER)
                    .build());
        }
        return pipes;
    }

    /** 取某一档魔源管道的方块实体类型。 */
    public static TileEntityTypeRegistryObject<SourcePipeTile> sourcePipe(SourcePipeTier tier) {
        return SOURCE_PIPES.get(tier);
    }

    /** 四档魔源管道的方块实体类型。 */
    public static Collection<TileEntityTypeRegistryObject<SourcePipeTile>> getSourcePipes() {
        return SOURCE_PIPES.values();
    }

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

    /** 魔源提炼机的方块实体类型：{@code mekars:source_converter}。 */
    public static final TileEntityTypeRegistryObject<SourceConverterTile> SOURCE_CONVERTER = TYPES
            .mekBuilder(ModBlocks.SOURCE_CONVERTER, SourceConverterTile::new)
            .clientTicker(TileEntityMekanism::tickClient)
            .serverTicker(TileEntityMekanism::tickServer)
            .withSimple(Capabilities.CONFIG_CARD)
            .build();


    /** 德格米模拟仓的方块实体类型：{@code mekars:drygmy_simulator}。 */
    public static final TileEntityTypeRegistryObject<DrygmySimulatorTile> DRYGMY_SIMULATOR = TYPES
            .mekBuilder(ModBlocks.DRYGMY_SIMULATOR, DrygmySimulatorTile::new)
            .clientTicker(TileEntityMekanism::tickClient)
            .serverTicker(TileEntityMekanism::tickServer)
            .withSimple(Capabilities.CONFIG_CARD)
            .build();

    /** 魔源附魔室的方块实体类型：{@code mekars:source_enchanting_room}。 */
    public static final TileEntityTypeRegistryObject<SourceEnchantingRoomTile> SOURCE_ENCHANTING_ROOM = TYPES
            .mekBuilder(ModBlocks.SOURCE_ENCHANTING_ROOM, SourceEnchantingRoomTile::new)
            .clientTicker(TileEntityMekanism::tickClient)
            .serverTicker(TileEntityMekanism::tickServer)
            .withSimple(Capabilities.CONFIG_CARD)
            .build();

    /**
     * 魔源附魔工厂的方块实体类型：{@code mekars:<tier>_source_enchanting_factory}。
     *
     * <p>各档共用同一个 {@link SourceEnchantingFactoryTile}，等级由所在方块反查，所以这里只是把方块传进去。</p>
     */
    private static final Map<FactoryTier, TileEntityTypeRegistryObject<SourceEnchantingFactoryTile>>
            SOURCE_ENCHANTING_FACTORIES = registerSourceEnchantingFactories();

    private static Map<FactoryTier, TileEntityTypeRegistryObject<SourceEnchantingFactoryTile>>
    registerSourceEnchantingFactories() {
        Map<FactoryTier, TileEntityTypeRegistryObject<SourceEnchantingFactoryTile>> factories =
                new EnumMap<>(FactoryTier.class);
        for (FactoryTier tier : ModBlockTypes.SOURCE_ENCHANTING_FACTORY_TIERS) {
            BlockRegistryObject<?, ?> block = ModBlocks.getSourceEnchantingFactory(tier);
            factories.put(tier, TYPES.mekBuilder(block, (pos, state) -> new SourceEnchantingFactoryTile(block, pos, state))
                    .clientTicker(TileEntityMekanism::tickClient)
                    .serverTicker(TileEntityMekanism::tickServer)
                    .withSimple(Capabilities.CONFIG_CARD)
                    .build());
        }
        return factories;
    }

    /** 某一档的附魔工厂方块实体类型；未接入的档位返回 {@code null}。 */
    @Nullable
    public static TileEntityTypeRegistryObject<SourceEnchantingFactoryTile> getSourceEnchantingFactory(FactoryTier tier) {
        return SOURCE_ENCHANTING_FACTORIES.get(tier);
    }

    /** 已接入的全部附魔工厂方块实体类型。 */
    public static Collection<TileEntityTypeRegistryObject<SourceEnchantingFactoryTile>> getSourceEnchantingFactories() {
        return SOURCE_ENCHANTING_FACTORIES.values();
    }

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
     * 德格米模拟工厂的方块实体类型：{@code mekars:<tier>_drygmy_simulator_factory}。
     *
     * <p>四档共用同一个 {@link DrygmySimulatorFactoryTile}，档位在构造时直接传进去（等级决定并行槽数与面板几何）。</p>
     */
    private static final Map<FactoryTier, TileEntityTypeRegistryObject<DrygmySimulatorFactoryTile>> DRYGMY_FACTORIES =
            registerDrygmyFactories();

    private static Map<FactoryTier, TileEntityTypeRegistryObject<DrygmySimulatorFactoryTile>> registerDrygmyFactories() {
        Map<FactoryTier, TileEntityTypeRegistryObject<DrygmySimulatorFactoryTile>> factories = new EnumMap<>(FactoryTier.class);
        for (FactoryTier tier : ModBlockTypes.DRYGMY_FACTORY_TIERS) {
            BlockRegistryObject<?, ?> block = ModBlocks.getDrygmyFactory(tier);
            factories.put(tier, TYPES.mekBuilder(block, (pos, state) -> new DrygmySimulatorFactoryTile(block, pos, state))
                    .clientTicker(TileEntityMekanism::tickClient)
                    .serverTicker(TileEntityMekanism::tickServer)
                    .withSimple(Capabilities.CONFIG_CARD)
                    .build());
        }
        return factories;
    }

    /** 取某一档的德格米模拟工厂方块实体类型。 */
    public static TileEntityTypeRegistryObject<DrygmySimulatorFactoryTile> getDrygmyFactory(FactoryTier tier) {
        return DRYGMY_FACTORIES.get(tier);
    }

    /** 已实装档位的德格米模拟工厂方块实体类型（按等级顺序）。 */
    public static Iterable<TileEntityTypeRegistryObject<DrygmySimulatorFactoryTile>> getDrygmyFactories() {
        return DRYGMY_FACTORIES.values();
    }

    /**
     * 四档魔源提炼工厂的方块实体类型：{@code mekars:<tier>_source_converter_factory}。
     *
     * <p>各档共用同一个 {@link SourceConverterFactoryTile}，等级由方块属性决定，所以这里只是把方块传进去。</p>
     */
    private static final Map<FactoryTier, TileEntityTypeRegistryObject<SourceConverterFactoryTile>> SOURCE_CONVERTER_FACTORIES =
            registerSourceConverterFactories();

    private static Map<FactoryTier, TileEntityTypeRegistryObject<SourceConverterFactoryTile>> registerSourceConverterFactories() {
        Map<FactoryTier, TileEntityTypeRegistryObject<SourceConverterFactoryTile>> factories = new EnumMap<>(FactoryTier.class);
        for (FactoryTier tier : FactoryTier.values()) {
            BlockRegistryObject<?, ?> block = ModBlocks.getSourceConverterFactory(tier);
            factories.put(tier, TYPES.mekBuilder(block, (pos, state) -> new SourceConverterFactoryTile(block, pos, state))
                    .clientTicker(TileEntityMekanism::tickClient)
                    .serverTicker(TileEntityMekanism::tickServer)
                    .withSimple(Capabilities.CONFIG_CARD)
                    .build());
        }
        return factories;
    }

    /** 取某一档的魔源提炼工厂方块实体类型。 */
    public static TileEntityTypeRegistryObject<SourceConverterFactoryTile> getSourceConverterFactory(FactoryTier tier) {
        return SOURCE_CONVERTER_FACTORIES.get(tier);
    }

    /** 四档魔源提炼工厂方块实体类型（按等级顺序）。 */
    public static Iterable<TileEntityTypeRegistryObject<SourceConverterFactoryTile>> getSourceConverterFactories() {
        return SOURCE_CONVERTER_FACTORIES.values();
    }

    /**
     * 四档魔源罐的方块实体类型注册器。
     *
     * <p>罐子不是 Mek 机器（不继承 {@code TileEntityMekanism}），所以不用 {@code TYPES.mekBuilder}，
     * 而是用 NeoForge 的普通 {@link DeferredRegister} + {@link BlockEntityType.Builder}；
     * 每档一个类型，等级由捕获的 {@link SourceJarTier} 固定。</p>
     */
    public static final DeferredRegister<BlockEntityType<?>> SOURCE_JAR_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MekArsMod.MODID);

    private static final Map<SourceJarTier, DeferredHolder<BlockEntityType<?>, BlockEntityType<MekarsSourceJarTile>>>
            SOURCE_JARS = registerSourceJars();

    private static Map<SourceJarTier, DeferredHolder<BlockEntityType<?>, BlockEntityType<MekarsSourceJarTile>>> registerSourceJars() {
        Map<SourceJarTier, DeferredHolder<BlockEntityType<?>, BlockEntityType<MekarsSourceJarTile>>> jars =
                new EnumMap<>(SourceJarTier.class);
        for (SourceJarTier tier : SourceJarTier.values()) {
            jars.put(tier, SOURCE_JAR_TYPES.register(tier.id(), () -> BlockEntityType.Builder
                    .of((pos, state) -> new MekarsSourceJarTile(tier, pos, state), ModBlocks.getSourceJar(tier).get())
                    .build(null)));
        }
        return jars;
    }

    /** 取某一档魔源罐的方块实体类型。 */
    public static BlockEntityType<MekarsSourceJarTile> sourceJar(SourceJarTier tier) {
        return SOURCE_JARS.get(tier).get();
    }

    /**
     * 五类魔源中转器的方块实体类型注册器。
     *
     * <p>中转器同样不是 Mek 机器（不继承 {@code TileEntityMekanism}），用普通
     * {@link DeferredRegister} + {@link BlockEntityType.Builder}；每个「类别 × 档位」一个类型，
     * 类别与档位由捕获的参数固定。类型参数统一写成 {@code BlockEntityType<RelayTile>}，
     * 这样客户端注册渲染器与能力注册都能用同一套代码。</p>
     */
    public static final DeferredRegister<BlockEntityType<?>> RELAY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MekArsMod.MODID);

    private static final Map<RelayKind, Map<RelayTier, DeferredHolder<BlockEntityType<?>, BlockEntityType<RelayTile>>>>
            RELAYS = registerRelays();

    private static Map<RelayKind, Map<RelayTier, DeferredHolder<BlockEntityType<?>, BlockEntityType<RelayTile>>>> registerRelays() {
        Map<RelayKind, Map<RelayTier, DeferredHolder<BlockEntityType<?>, BlockEntityType<RelayTile>>>> relays =
                new EnumMap<>(RelayKind.class);
        for (RelayKind kind : RelayKind.values()) {
            Map<RelayTier, DeferredHolder<BlockEntityType<?>, BlockEntityType<RelayTile>>> byTier =
                    new EnumMap<>(RelayTier.class);
            for (RelayTier tier : RelayTier.values()) {
                byTier.put(tier, RELAY_TYPES.register(kind.blockId(tier), () -> BlockEntityType.Builder
                        .of((pos, state) -> kind.createTile(tier, pos, state), ModBlocks.getRelay(kind, tier).get())
                        .build(null)));
            }
            relays.put(kind, byTier);
        }
        return relays;
    }

    /** 取某一类某一档中转器的方块实体类型。 */
    public static BlockEntityType<RelayTile> relay(RelayKind kind, RelayTier tier) {
        return RELAYS.get(kind).get(tier).get();
    }

    private ModBlockEntities() {
    }
}
