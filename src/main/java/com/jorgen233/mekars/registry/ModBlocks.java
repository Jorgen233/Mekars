package com.jorgen233.mekars.registry;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.block.ItemBlockMekarsFactory;
import com.jorgen233.mekars.block.MekarsMachineBlock;
import com.jorgen233.mekars.relay.MekarsRelayBlock;
import com.jorgen233.mekars.relay.MekarsRelayItem;
import com.jorgen233.mekars.relay.RelayKind;
import com.jorgen233.mekars.relay.RelayTier;
import com.jorgen233.mekars.sourcejar.MekarsSourceJarBlock;
import com.jorgen233.mekars.sourcejar.MekarsSourceJarItem;
import com.jorgen233.mekars.sourcejar.SourceJarTier;
import com.jorgen233.mekars.sourcepipe.ItemBlockSourcePipe;
import com.jorgen233.mekars.sourcepipe.SourcePipeBlock;
import com.jorgen233.mekars.sourcepipe.SourcePipeTier;
import mekanism.common.attachments.containers.ContainerType;
import mekanism.common.attachments.containers.item.ItemSlotsBuilder;
import mekanism.common.registration.impl.BlockDeferredRegister;
import mekanism.common.registration.impl.BlockRegistryObject;
import mekanism.common.tier.FactoryTier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.MapColor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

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

    /** 四档魔源罐的方块注册器（罐子不是 Mek 机器，单独注册）。 */
    public static final BlockDeferredRegister JARS = new BlockDeferredRegister(MekArsMod.MODID);

    /** 五类魔源中转器的方块注册器（同样不是 Mek 机器，单独注册）。 */
    public static final BlockDeferredRegister RELAYS = new BlockDeferredRegister(MekArsMod.MODID);

    /** 魔源管道方块注册器（沿用 Mek 管道方块体系，单独注册）。 */
    public static final BlockDeferredRegister PIPES = new BlockDeferredRegister(MekArsMod.MODID);

    /** 四档魔源管道方块：{@code mekars:<tier>_source_pipe}。 */
    private static final Map<SourcePipeTier, BlockRegistryObject<SourcePipeBlock, ItemBlockSourcePipe>> SOURCE_PIPES =
            registerSourcePipes();

    private static Map<SourcePipeTier, BlockRegistryObject<SourcePipeBlock, ItemBlockSourcePipe>> registerSourcePipes() {
        Map<SourcePipeTier, BlockRegistryObject<SourcePipeBlock, ItemBlockSourcePipe>> pipes =
                new EnumMap<>(SourcePipeTier.class);
        for (SourcePipeTier tier : SourcePipeTier.values()) {
            pipes.put(tier, PIPES.register(tier.id() + "_source_pipe",
                    () -> new SourcePipeBlock(ModBlockTypes.getSourcePipeType(tier)),
                    ItemBlockSourcePipe::new));
        }
        return pipes;
    }

    /** 取某一档魔源管道方块。 */
    public static BlockRegistryObject<SourcePipeBlock, ItemBlockSourcePipe> getSourcePipe(SourcePipeTier tier) {
        return SOURCE_PIPES.get(tier);
    }

    /** 四档魔源管道方块（按等级顺序）。 */
    public static Iterable<BlockRegistryObject<SourcePipeBlock, ItemBlockSourcePipe>> getSourcePipes() {
        return SOURCE_PIPES.values();
    }

    /** 全部单方块机器（按创造页签展示顺序）。 */
    public static List<BlockRegistryObject<?, ?>> singleMachines() {
        return List.of(SOURCE_GENERATOR, SOURCE_CONVERTER, IMBUEMENT_MACHINE, DRYGMY_SIMULATOR, SOURCE_ENCHANTING_ROOM);
    }

    /** 全部工厂方块（按创造页签展示顺序：德格米 → 灌注 → 提炼 → 附魔）。 */
    public static List<BlockRegistryObject<?, ?>> factoryBlocks() {
        List<BlockRegistryObject<?, ?>> blocks = new ArrayList<>();
        for (BlockRegistryObject<?, ?> factory : getDrygmyFactories()) {
            blocks.add(factory);
        }
        for (BlockRegistryObject<?, ?> factory : getImbuementFactories()) {
            blocks.add(factory);
        }
        for (BlockRegistryObject<?, ?> factory : getSourceConverterFactories()) {
            blocks.add(factory);
        }
        for (BlockRegistryObject<?, ?> factory : getSourceEnchantingFactories()) {
            blocks.add(factory);
        }
        return List.copyOf(blocks);
    }

    /** 全部机器方块：单方块机器 + 工厂。 */
    public static List<BlockRegistryObject<?, ?>> machineBlocks() {
        List<BlockRegistryObject<?, ?>> blocks = new ArrayList<>(singleMachines());
        blocks.addAll(factoryBlocks());
        return List.copyOf(blocks);
    }

    /** 魔源发电机方块：{@code mekars:source_generator}。 */
    public static final BlockRegistryObject<?, ?> SOURCE_GENERATOR = withItemSlots(MACHINES.registerDetails(
            "source_generator",
            () -> new MekarsMachineBlock<>(ModBlockTypes.SOURCE_GENERATOR_TYPE, props -> props.mapColor(MapColor.METAL))),
            slots -> slots.addBasic(1).addEnergy());

    /** 魔源灌注机方块：{@code mekars:imbuement_machine}。 */
    public static final BlockRegistryObject<?, ?> IMBUEMENT_MACHINE = withItemSlots(MACHINES.registerDetails(
            "imbuement_machine",
            () -> new MekarsMachineBlock<>(ModBlockTypes.IMBUEMENT_MACHINE_TYPE, props -> props.mapColor(MapColor.METAL))),
            // 顺序与 ImbuementMachineTile#getInitialInventory 一致：源槽、主输入、8 个基座、输出、能量
            slots -> slots.addBasic(1).addInput(1).addBasic(8).addOutput(1).addEnergy());

    /** 魔源提炼机方块：{@code mekars:source_converter}。 */
    public static final BlockRegistryObject<?, ?> SOURCE_CONVERTER = withItemSlots(MACHINES.registerDetails(
            "source_converter",
            () -> new MekarsMachineBlock<>(ModBlockTypes.SOURCE_CONVERTER_TYPE, props -> props.mapColor(MapColor.METAL))),
            // 顺序与 SourceConverterTile#getInitialInventory 一致：主输入、能量、源罐
            slots -> slots.addInput(1).addEnergy().addBasic(1));

    /** 德格米模拟仓方块：{@code mekars:drygmy_simulator}。 */
    public static final BlockRegistryObject<?, ?> DRYGMY_SIMULATOR = withItemSlots(MACHINES.registerDetails(
            "drygmy_simulator",
            () -> new MekarsMachineBlock<>(ModBlockTypes.DRYGMY_SIMULATOR_TYPE, props -> props.mapColor(MapColor.METAL))),
            // 顺序与 DrygmySimulatorTile#getInitialInventory 一致：源槽、罐槽、6 个产物格、能量
            slots -> slots.addBasic(1).addBasic(1).addOutput(6).addEnergy());

    /** 魔源附魔室方块：{@code mekars:source_enchanting_room}。 */
    public static final BlockRegistryObject<?, ?> SOURCE_ENCHANTING_ROOM = withItemSlots(MACHINES.registerDetails(
            "source_enchanting_room",
            () -> new MekarsMachineBlock<>(ModBlockTypes.SOURCE_ENCHANTING_ROOM_TYPE, props -> props.mapColor(MapColor.METAL))),
            // 顺序与 SourceEnchantingRoomTile#getInitialInventory 一致：8 红格、黄格、蓝格、罐槽、能量
            slots -> slots.addInput(8).addBasic(1).addOutput(1).addBasic(1).addEnergy());

    /**
     * 魔源附魔工厂方块：{@code mekars:<tier>_source_enchanting_factory}。
     *
     * <p>只注册 {@link ModBlockTypes#SOURCE_ENCHANTING_FACTORY_TIERS} 里列出的档位；其余档位接入时
     * 把档位加进那个列表即可，注册、方块实体、容器与资源按同一条线扩。</p>
     */
    private static final TierMap<BlockRegistryObject<?, ?>> SOURCE_ENCHANTING_FACTORIES =
            registerSourceEnchantingFactories();

    private static TierMap<BlockRegistryObject<?, ?>> registerSourceEnchantingFactories() {
        return TierMap.of(ModBlockTypes.SOURCE_ENCHANTING_FACTORY_TIERS, tier -> withItemSlots(MACHINES.register(
                TierMap.id(tier, "source_enchanting_factory"),
                () -> new MekarsMachineBlock<>(ModBlockTypes.getSourceEnchantingFactoryType(tier),
                        props -> props.mapColor(MapColor.METAL)),
                ItemBlockMekarsFactory::new),
                slots -> {
                    // 顺序与 SourceEnchantingFactoryTile 的建槽顺序一致：每单元 8 红格 + 黄格 + 蓝格
                    for (int unit = 0; unit < tier.processes; unit++) {
                        slots.addInput(8).addBasic(1).addOutput(1);
                    }
                    slots.addBasic(1).addEnergy();
                }));
    }

    /**
     * 给机器物品补上「随身物品栏」的默认槽位构造器（{@code ContainerType.ITEM}）。
     *
     * <p>Mek 的机器方块带 {@code AttributeInventory}，破坏时战利品表会把机器内的槽位内容写进物品的
     * {@code mekanism:items} 组件。若物品侧没有对应的槽位构造器，任何读取该组件的行为都会抛
     * {@code IllegalArgumentException: No known containers for item ...}——例如悬停出详情、
     * 或 AE2 样板供应器渲染样板里的机器物品。</p>
     *
     * <p><b>槽位数与顺序必须与方块实体建槽完全一致</b>：{@code TileEntityMekanism#applyInventorySlots}
     * 只在数量相等时按索引还原，数量对不上会静默丢失内容。这里不模拟原槽位的谓词（还原走
     * {@code setStackUnchecked} 本来也绕过校验），只保证数量与次序。</p>
     *
     * @param block  已注册的机器方块
     * @param slots  按方块实体建槽顺序追加槽位的构造器
     */
    private static <B extends Block, I extends Item> BlockRegistryObject<B, I> withItemSlots(
            BlockRegistryObject<B, I> block, Consumer<ItemSlotsBuilder> slots) {
        return block.forItemHolder(holder -> holder.addAttachmentOnlyContainers(ContainerType.ITEM, () -> {
            ItemSlotsBuilder builder = ItemSlotsBuilder.builder();
            slots.accept(builder);
            return builder.build();
        }));
    }

    /** 某一档的附魔工厂方块；未接入的档位返回 {@code null}。 */
    @Nullable
    public static BlockRegistryObject<?, ?> getSourceEnchantingFactory(FactoryTier tier) {
        return SOURCE_ENCHANTING_FACTORIES.get(tier);
    }

    /** 已接入的全部附魔工厂方块（创造物品栏与能力注册按它遍历）。 */
    public static Collection<BlockRegistryObject<?, ?>> getSourceEnchantingFactories() {
        return SOURCE_ENCHANTING_FACTORIES.values();
    }

    /**
     * 四档魔源灌注工厂方块：{@code mekars:<tier>_imbuement_factory}。
     *
     * <p>方块物品用 {@link ItemBlockMekarsFactory}，物品名按等级着色。</p>
     */
    private static final TierMap<BlockRegistryObject<?, ?>> IMBUEMENT_FACTORIES = registerImbuementFactories();

    private static TierMap<BlockRegistryObject<?, ?>> registerImbuementFactories() {
        return TierMap.all(tier -> withItemSlots(MACHINES.register(
                TierMap.id(tier, "imbuement_factory"),
                () -> new MekarsMachineBlock<>(ModBlockTypes.getImbuementFactoryType(tier), props -> props.mapColor(MapColor.METAL)),
                ItemBlockMekarsFactory::new),
                // 顺序与 ImbuementFactoryTile#addSlots 一致：每并行槽「输出 + 输入」，然后源槽、8 个基座、能量
                slots -> {
                    for (int process = 0; process < tier.processes; process++) {
                        slots.addOutput(1).addInput(1);
                    }
                    slots.addBasic(1).addBasic(8).addEnergy();
                }));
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
     * 德格米模拟工厂方块：{@code mekars:<tier>_drygmy_simulator_factory}。
     *
     * <p>档位取自 {@link ModBlockTypes#DRYGMY_FACTORY_TIERS}（当前只有基础档）；方块物品用
     * {@link ItemBlockMekarsFactory}，物品名按等级着色。</p>
     */
    private static final TierMap<BlockRegistryObject<?, ?>> DRYGMY_FACTORIES = registerDrygmyFactories();

    private static TierMap<BlockRegistryObject<?, ?>> registerDrygmyFactories() {
        return TierMap.of(ModBlockTypes.DRYGMY_FACTORY_TIERS, tier -> withItemSlots(MACHINES.register(
                TierMap.id(tier, "drygmy_simulator_factory"),
                () -> new MekarsMachineBlock<>(ModBlockTypes.getDrygmyFactoryType(tier),
                        props -> props.mapColor(MapColor.METAL)),
                ItemBlockMekarsFactory::new),
                // 顺序与 DrygmySimulatorFactoryTile 的建槽顺序一致：每并行槽一只罐、每槽 2 列 × 3 行产物，然后源槽、能量
                slots -> slots.addBasic(tier.processes).addOutput(tier.processes * 6).addBasic(1).addEnergy()));
    }

    /** 取某一档的德格米模拟工厂方块。 */
    public static BlockRegistryObject<?, ?> getDrygmyFactory(FactoryTier tier) {
        return DRYGMY_FACTORIES.get(tier);
    }

    /** 已实装档位的德格米模拟工厂方块（按等级顺序）。 */
    public static Iterable<BlockRegistryObject<?, ?>> getDrygmyFactories() {
        return DRYGMY_FACTORIES.values();
    }

    /**
     * 四档魔源提炼工厂方块：{@code mekars:<tier>_source_converter_factory}。
     *
     * <p>方块物品用 {@link ItemBlockMekarsFactory}，物品名按等级着色。</p>
     */
    private static final TierMap<BlockRegistryObject<?, ?>> SOURCE_CONVERTER_FACTORIES =
            registerSourceConverterFactories();

    private static TierMap<BlockRegistryObject<?, ?>> registerSourceConverterFactories() {
        return TierMap.all(tier -> withItemSlots(MACHINES.register(
                TierMap.id(tier, "source_converter_factory"),
                () -> new MekarsMachineBlock<>(ModBlockTypes.getSourceConverterFactoryType(tier), props -> props.mapColor(MapColor.METAL)),
                ItemBlockMekarsFactory::new),
                // 顺序与 SourceConverterFactoryTile#addSlots 一致：每并行槽一个输入，最后一个源罐
                slots -> slots.addInput(tier.processes).addBasic(1)));
    }

    /** 取某一档的魔源提炼工厂方块。 */
    public static BlockRegistryObject<?, ?> getSourceConverterFactory(FactoryTier tier) {
        return SOURCE_CONVERTER_FACTORIES.get(tier);
    }

    /** 四档魔源提炼工厂方块（按等级顺序）。 */
    public static Iterable<BlockRegistryObject<?, ?>> getSourceConverterFactories() {
        return SOURCE_CONVERTER_FACTORIES.values();
    }

    /**
     * 四档魔源罐方块：{@code mekars:<tier>_source_jar}。
     *
     * <p>与 Ars 源罐一样是普通方块（不是 Mek 机器），物品用 {@link MekarsSourceJarItem}。</p>
     */
    private static final Map<SourceJarTier, BlockRegistryObject<MekarsSourceJarBlock, MekarsSourceJarItem>> SOURCE_JARS =
            registerSourceJars();

    private static Map<SourceJarTier, BlockRegistryObject<MekarsSourceJarBlock, MekarsSourceJarItem>> registerSourceJars() {
        Map<SourceJarTier, BlockRegistryObject<MekarsSourceJarBlock, MekarsSourceJarItem>> jars =
                new EnumMap<>(SourceJarTier.class);
        for (SourceJarTier tier : SourceJarTier.values()) {
            jars.put(tier, JARS.register(tier.id(), () -> new MekarsSourceJarBlock(tier), MekarsSourceJarItem::new));
        }
        return jars;
    }

    /** 取某一档的魔源罐方块。 */
    public static BlockRegistryObject<MekarsSourceJarBlock, MekarsSourceJarItem> getSourceJar(SourceJarTier tier) {
        return SOURCE_JARS.get(tier);
    }

    /** 全部四档魔源罐（按等级顺序）。 */
    public static Iterable<BlockRegistryObject<MekarsSourceJarBlock, MekarsSourceJarItem>> getSourceJars() {
        return SOURCE_JARS.values();
    }

    /**
     * 五类魔源中转器的方块：{@code mekars:<tier>_source_<kind>}。
     *
     * <p>与 Ars 的中转器一样是普通方块（不是 Mek 机器），物品用 {@link MekarsRelayItem}
     * （GeckoLib 3D 物品模型）。每类四档，注册名与贴图目录名一致。</p>
     */
    private static final Map<RelayKind, Map<RelayTier, BlockRegistryObject<MekarsRelayBlock, MekarsRelayItem>>> RELAY_BLOCKS =
            registerRelays();

    private static Map<RelayKind, Map<RelayTier, BlockRegistryObject<MekarsRelayBlock, MekarsRelayItem>>> registerRelays() {
        Map<RelayKind, Map<RelayTier, BlockRegistryObject<MekarsRelayBlock, MekarsRelayItem>>> relays =
                new EnumMap<>(RelayKind.class);
        for (RelayKind kind : RelayKind.values()) {
            Map<RelayTier, BlockRegistryObject<MekarsRelayBlock, MekarsRelayItem>> byTier = new EnumMap<>(RelayTier.class);
            for (RelayTier tier : RelayTier.values()) {
                byTier.put(tier, RELAYS.register(kind.blockId(tier),
                        () -> new MekarsRelayBlock(kind, tier), MekarsRelayItem::new));
            }
            relays.put(kind, byTier);
        }
        return relays;
    }

    /** 取某一类某一档的中转器方块。 */
    public static BlockRegistryObject<MekarsRelayBlock, MekarsRelayItem> getRelay(RelayKind kind, RelayTier tier) {
        return RELAY_BLOCKS.get(kind).get(tier);
    }

    /** 某一类中转器的四档方块（按等级顺序）。 */
    public static Iterable<BlockRegistryObject<MekarsRelayBlock, MekarsRelayItem>> getRelays(RelayKind kind) {
        return RELAY_BLOCKS.get(kind).values();
    }

    private ModBlocks() {
    }
}
