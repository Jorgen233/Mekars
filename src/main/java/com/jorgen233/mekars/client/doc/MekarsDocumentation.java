package com.jorgen233.mekars.client.doc;

import com.hollingsworth.arsnouveau.api.documentation.ReloadDocumentationEvent;
import com.hollingsworth.arsnouveau.api.documentation.builder.DocEntryBuilder;
import com.hollingsworth.arsnouveau.api.documentation.entry.DocEntry;
import com.hollingsworth.arsnouveau.api.documentation.entry.TextEntry;
import com.hollingsworth.arsnouveau.api.registry.DocumentationRegistry;
import com.hollingsworth.arsnouveau.setup.registry.Documentation;
import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.registry.ModBlockTypes;
import com.jorgen233.mekars.registry.ModBlocks;
import com.jorgen233.mekars.registry.ModItems;
import com.jorgen233.mekars.relay.RelayKind;
import com.jorgen233.mekars.relay.RelayTier;
import com.jorgen233.mekars.sourcejar.SourceJarTier;
import com.jorgen233.mekars.sourcepipe.SourcePipeTier;
import mekanism.common.registries.MekanismItems;
import mekanism.common.tier.FactoryTier;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * 把魔源罐与魔源中转器写进新生魔艺的「残破的宝典」。
 *
 * <p>入口是 {@link ReloadDocumentationEvent.AddEntries}：Ars 每次登录 / 数据包重载都会在客户端重建文档，
 * 建完自带条目、建搜索索引之前把这个事件 post 到游戏总线，所以这里注册的条目既能显示也能被搜索。
 * 事件只能订阅（Ars 的构造器是 private），文档也只在客户端存在（构建过程要用客户端世界与字体），
 * 因此整个类只挂在 {@link Dist#CLIENT} 上。</p>
 *
 * <p>魔源相关内容都放进 Ars 自带的「魔源」分类（{@link DocumentationRegistry#SOURCE}）：
 * 魔源罐升级、五类中转器升级与魔源管道升级，排序值 7400 起，远离 Ars 自带的 0 / 100，给其他附属模组留空档。
 * 每个条目内部按档位两页一组：介绍页（带物品图标标题）+ 配方页，四档依次排列，翻页即可看到下一档。</p>
 *
 * <p>配方页不写死材料：{@link DocEntryBuilder#withCraftingPages(net.minecraft.world.level.ItemLike)}
 * 用物品注册名当配方 id，去客户端 {@code RecipeManager} 里查真实的附魔装置配方
 * （本模组的升级配方 id 与物品 id 相同）。整合包改配方后书里会跟着变。</p>
 */
@EventBusSubscriber(modid = MekArsMod.MODID, value = Dist.CLIENT)
public final class MekarsDocumentation {

    private static final String ARS_NAMESPACE = "ars_nouveau";

    /** 「魔源」分类里的排序值：Ars 自带条目用 0 / 100，这里远离它们。 */
    private static final int SORT_NUM_JARS = 7400;

    /** 五类中转器依次排 7401–7405，顺序取 {@link RelayKind} 的声明顺序。 */
    private static final int SORT_NUM_RELAYS = 7401;

    /** 魔源管道升级：排在五类中转器升级之后。 */
    private static final int SORT_NUM_SOURCE_PIPES = 7406;

    /** 附魔室与附魔工厂：排在「合成与自动化」分类里 Ars 自带条目之后。 */
    private static final int SORT_NUM_ENCHANTING_ROOM = 7500;
    private static final int SORT_NUM_ENCHANTING_FACTORIES = 7530;

    /** 灌注机与灌注工厂：分类内的第一个机器族（其后是提炼 7460、附魔 7500、德格米 7560）。 */
    private static final int SORT_NUM_IMBUEMENT_MACHINE = 7400;
    private static final int SORT_NUM_IMBUEMENT_FACTORIES = 7410;

    /** 提炼机与提炼工厂。 */
    private static final int SORT_NUM_REFINER_MACHINE = 7460;
    private static final int SORT_NUM_REFINER_FACTORIES = 7470;

    /** 德格米模拟仓与模拟工厂：分类里最后一族。 */
    private static final int SORT_NUM_DRYGMY_MACHINE = 7560;
    private static final int SORT_NUM_DRYGMY_FACTORIES = 7570;

    /** MekaSuit 安装纤维：排在「物品与装备/盔甲」分类末尾。 */
    private static final int SORT_NUM_MEKASUIT_FIBERS = 7500;

    private MekarsDocumentation() {
    }

    @SubscribeEvent
    public static void onAddEntries(ReloadDocumentationEvent.AddEntries event) {
        addSourceJarEntry();
        for (RelayKind kind : RelayKind.values()) {
            addRelayEntry(kind);
        }
        addSourcePipeEntry();
        DocEntry imbuement = addImbuementEntry();
        addImbuementFactoriesEntry(imbuement);
        DocEntry refiner = addRefinerEntry();
        addRefinerFactoriesEntry(refiner);
        DocEntry room = addEnchantingRoomEntry();
        addEnchantingFactoriesEntry(room);
        DocEntry drygmy = addDrygmyEntry();
        addDrygmyFactoriesEntry(drygmy);
        addMekasuitFiberEntry();
    }

    /** 四档魔源罐：一个条目内四档各「介绍 + 配方」。 */
    private static void addSourceJarEntry() {
        DocEntryBuilder builder = new DocEntryBuilder(MekArsMod.MODID, DocumentationRegistry.SOURCE, "source_jars")
                .withIcon(ModBlocks.getSourceJar(SourceJarTier.BASIC).asItem())
                .withSortNum(SORT_NUM_JARS);

        for (SourceJarTier tier : SourceJarTier.values()) {
            Item item = ModBlocks.getSourceJar(tier).asItem();
            builder.withIntroPageNoIncrement(
                            Component.translatable(MekArsMod.MODID + ".page." + tier.id()),
                            itemName(item),
                            new ItemStack(item))
                    .withCraftingPages(item);
        }

        relatedToArs(Documentation.addPage(builder), "source_jar");
    }

    /** 五类中转器各一个条目：一个条目内四档各「介绍 + 升级配方」。 */
    private static void addRelayEntry(RelayKind kind) {
        DocEntryBuilder builder = new DocEntryBuilder(MekArsMod.MODID, DocumentationRegistry.SOURCE, kind.id() + "_upgrade")
                .withIcon(ModBlocks.getRelay(kind, RelayTier.BASIC).asItem())
                .withSortNum(SORT_NUM_RELAYS + kind.ordinal());

        for (RelayTier tier : RelayTier.values()) {
            Item item = ModBlocks.getRelay(kind, tier).asItem();
            builder.withIntroPageNoIncrement(
                            relayPage(kind, tier),
                            itemName(item),
                            new ItemStack(item))
                    .withCraftingPages(item);
        }

        relatedToArs(Documentation.addPage(builder), arsRelayId(kind));
    }

    /**
     * 中转器介绍页的正文。
     *
     * <p>行序固定：速率 → 行为完全一致（折跃型把损耗说明括在同一行）→ 可由同级中转器升级而来（普通型没有）→ 可用扳手拆卸。
     * 速率取自运行期探测的结果（{@link RelayKind#value}），所以整合包改了 Ars 基准值时书里的数字会跟着变。</p>
     */
    private static Component relayPage(RelayKind kind, RelayTier tier) {
        MutableComponent text = Component.translatable(
                "mekars.doc.relay.rate",
                formatCount(kind.value(tier)));

        text.append("\n").append(Component.translatable(
                kind == RelayKind.WARP ? "mekars.doc.relay.behavior_warp" : "mekars.doc.relay.behavior",
                Component.translatable("mekars.doc.kind." + kind.id())));

        if (kind != RelayKind.RELAY) {
            text.append("\n").append(Component.translatable(
                    "mekars.doc.relay.from",
                    itemName(ModBlocks.getRelay(RelayKind.RELAY, tier).asItem())));
        }

        text.append("\n").append(Component.translatable("mekars.doc.relay.wrench"));
        return text;
    }

    /** Ars 侧对应中转器页面的路径（Ars 的注册名里，四类都带 {@code relay_} 前缀）。 */
    private static String arsRelayId(RelayKind kind) {
        return kind == RelayKind.RELAY ? "relay" : "relay_" + kind.id();
    }

    // ------------------------------------------------------------------
    // 魔源管道（「魔源」分类）
    // ------------------------------------------------------------------

    /**
     * 四档魔源管道：一个条目内四档各「介绍 + 合成配方」，末尾一页说明页。
     *
     * <p>相关页只从管道条目单向链到魔源罐升级与五类中转器升级，已有的条目内容不做改动。</p>
     */
    private static void addSourcePipeEntry() {
        DocEntryBuilder builder = new DocEntryBuilder(MekArsMod.MODID, DocumentationRegistry.SOURCE, "source_pipe")
                .withIcon(ModBlocks.getSourcePipe(SourcePipeTier.BASIC).asItem())
                .withSortNum(SORT_NUM_SOURCE_PIPES);

        for (SourcePipeTier tier : SourcePipeTier.values()) {
            Item item = ModBlocks.getSourcePipe(tier).asItem();
            builder.withIntroPageNoIncrement(
                            pipePage(tier),
                            itemName(item),
                            new ItemStack(item))
                    .withCraftingPages(item);
        }
        builder.withTextPage(Component.translatable("mekars.doc.pipe.notes"));

        DocEntry entry = Documentation.addPage(builder);
        relate(entry, rl("source_jars"));
        for (RelayKind kind : RelayKind.values()) {
            relate(entry, rl(kind.id() + "_upgrade"));
        }
    }

    /** 魔源管道介绍页的正文：容量 → 抽出速率 → 可由上一档升级而来（基础档没有）。 */
    private static Component pipePage(SourcePipeTier tier) {
        MutableComponent text = Component.translatable(
                "mekars.doc.pipe.capacity",
                formatCount(tier.capacity()));
        text.append("\n").append(Component.translatable(
                "mekars.doc.pipe.pull",
                formatCount(tier.pull()),
                formatCount(tier.pull() * 20)));
        if (tier != SourcePipeTier.BASIC) {
            text.append("\n").append(Component.translatable(
                    "mekars.doc.pipe.from",
                    itemName(ModBlocks.getSourcePipe(SourcePipeTier.values()[tier.ordinal() - 1])
                            .asItem())));
        }
        return text;
    }

    // ------------------------------------------------------------------
    // 灌注机与灌注工厂（「合成与自动化」分类）
    // ------------------------------------------------------------------

    /** 魔源灌注机：介绍 + 选择配方 + 两张合成配方。 */
    private static DocEntry addImbuementEntry() {
        Item item = ModBlocks.IMBUEMENT_MACHINE.asItem();
        DocEntry entry = Documentation.addPage(
                new DocEntryBuilder(MekArsMod.MODID, DocumentationRegistry.CRAFTING, item)
                        .withSortNum(SORT_NUM_IMBUEMENT_MACHINE)
                        .withIntroPageNoIncrement(
                                Component.translatable("mekars.doc.imbuement.intro"),
                                itemName(item),
                                new ItemStack(item))
                        .withTextPage(Component.translatable("mekars.doc.imbuement.selection"))
                        // 工作台版：配方 id 与物品 id 相同
                        .withCraftingPages(item)
                        // 奥数台座版：配方 id 与物品 id 不同，显式指定
                        .withCraftingPages(rl("imbuement_machine_from_platform"), item));
        relatedToArs(entry, "imbuement_chamber");
        return entry;
    }

    /** 四档灌注工厂：总览 + 四档一览 + 四张升级配方。 */
    private static void addImbuementFactoriesEntry(DocEntry machine) {
        addFactoriesEntry("imbuement_factories", ModBlocks.getImbuementFactory(FactoryTier.BASIC).asItem(),
                SORT_NUM_IMBUEMENT_FACTORIES,
                "mekars.doc.imbuement.factory", "mekars.page.imbuement_factories",
                "mekars.doc.imbuement.factory.line",
                tier -> ModBlocks.getImbuementFactory(tier).asItem(), machine,
                ModBlockTypes.STANDARD_FACTORY_TIERS);
    }

    // ------------------------------------------------------------------
    // 提炼机与提炼工厂（「合成与自动化」分类）
    // ------------------------------------------------------------------

    /** 魔源提炼机：介绍 + 魔源的去向 + 合成配方。 */
    private static DocEntry addRefinerEntry() {
        Item item = ModBlocks.SOURCE_CONVERTER.asItem();
        DocEntry entry = Documentation.addPage(
                new DocEntryBuilder(MekArsMod.MODID, DocumentationRegistry.CRAFTING, item)
                        .withSortNum(SORT_NUM_REFINER_MACHINE)
                        .withIntroPageNoIncrement(
                                Component.translatable("mekars.doc.refiner.intro"),
                                itemName(item),
                                new ItemStack(item))
                        .withTextPage(Component.translatable("mekars.doc.refiner.output"))
                        .withCraftingPages(item));
        relatedToArs(entry, "source_jar");
        relate(entry, rl("source_jars"));
        return entry;
    }

    /** 四档提炼工厂：总览 + 四档一览 + 四张升级配方。 */
    private static void addRefinerFactoriesEntry(DocEntry machine) {
        addFactoriesEntry("source_converter_factories",
                ModBlocks.getSourceConverterFactory(FactoryTier.BASIC).asItem(),
                SORT_NUM_REFINER_FACTORIES,
                "mekars.doc.refiner.factory", "mekars.page.source_converter_factories",
                "mekars.doc.refiner.factory.line",
                tier -> ModBlocks.getSourceConverterFactory(tier).asItem(), machine,
                ModBlockTypes.STANDARD_FACTORY_TIERS);
    }

    // ------------------------------------------------------------------
    // 德格米模拟仓与模拟工厂（「合成与自动化」分类）
    // ------------------------------------------------------------------

    /** 德格米模拟仓：介绍（含空罐与黑名单、NBT 开关）+ 电与源 + 合成配方。 */
    private static DocEntry addDrygmyEntry() {
        Item item = ModBlocks.DRYGMY_SIMULATOR.asItem();
        DocEntry entry = Documentation.addPage(
                new DocEntryBuilder(MekArsMod.MODID, DocumentationRegistry.CRAFTING, item)
                        .withSortNum(SORT_NUM_DRYGMY_MACHINE)
                        .withIntroPageNoIncrement(
                                Component.translatable("mekars.doc.drygmy.intro"),
                                itemName(item),
                                new ItemStack(item))
                        .withTextPage(Component.translatable("mekars.doc.drygmy.power"))
                        .withCraftingPages(item));
        relatedToArs(entry, "drygmy");
        return entry;
    }

    /** 四档德格米模拟工厂：总览 + 四档一览 + 四张升级配方。 */
    private static void addDrygmyFactoriesEntry(DocEntry machine) {
        addFactoriesEntry("drygmy_simulator_factories", ModBlocks.getDrygmyFactory(FactoryTier.BASIC).asItem(),
                SORT_NUM_DRYGMY_FACTORIES,
                "mekars.doc.drygmy.factory", "mekars.page.drygmy_simulator_factories",
                "mekars.doc.drygmy.factory.line",
                tier -> ModBlocks.getDrygmyFactory(tier).asItem(), machine,
                ModBlockTypes.STANDARD_FACTORY_TIERS);
    }

    // ------------------------------------------------------------------
    // MekaSuit 安装纤维（「物品与装备/盔甲」分类）
    // ------------------------------------------------------------------

    /**
     * MekaSuit 安装纤维：四组「模块介绍 + 合成配方」跨页。
     *
     * <p>每个模块的左页固定用单页 {@link TextEntry}（物品图标、名称与描述），右页查真实的附魔装置配方；
     * 这里不用自动分页，保证左右页始终按「介绍 + 配方」成对。</p>
     */
    private static void addMekasuitFiberEntry() {
        DocEntryBuilder builder = new DocEntryBuilder(
                MekArsMod.MODID, DocumentationRegistry.ARMOR, "mekasuit_fiber_installation")
                .withIcon(MekanismItems.MEKASUIT_HELMET)
                .withSortNum(SORT_NUM_MEKASUIT_FIBERS);
        addMekasuitModule(builder, "mana_boost_unit", ModItems.MANA_BOOST_UNIT.asItem());
        addMekasuitModule(builder, "mana_regen_unit", ModItems.MANA_REGEN_UNIT.asItem());
        addMekasuitModule(builder, "spell_fiber_unit", ModItems.SPELL_FIBER_UNIT.asItem());
        addMekasuitModule(builder, "fiber_upgrade_unit", ModItems.FIBER_UPGRADE_UNIT.asItem());
        Documentation.addPage(builder);
    }

    /**
     * 单个模块的介绍页与配方页。
     *
     * <p>配方 id 是模块注册名（如 {@code mana_boost_unit}），而物品注册名带 {@code module_} 前缀，
     * 两者不同，必须显式指定配方 id，不能用 {@code withCraftingPages(item)}。</p>
     */
    private static void addMekasuitModule(DocEntryBuilder builder, String moduleId, Item item) {
        builder.withPage(TextEntry.create(
                        Component.translatable("description." + MekArsMod.MODID + "." + moduleId),
                        itemName(item),
                        new ItemStack(item)))
                .withCraftingPages(rl(moduleId), item);
    }

    // ------------------------------------------------------------------
    // 附魔室与附魔工厂（「合成与自动化」分类）
    // ------------------------------------------------------------------

    /**
     * 魔源附魔室：介绍 + 自动化与锁定 + 两张合成配方。
     *
     * <p>格子名单独成键、当参数传给译文，中英文都能自由排词序。**不要加颜色**：宝典的正文渲染会把样式
     * 统一成正文黑色（实测带样式的子组件也显示为黑字），拼样式只是白费。</p>
     */
    private static DocEntry addEnchantingRoomEntry() {
        Item item = ModBlocks.SOURCE_ENCHANTING_ROOM.asItem();
        DocEntry entry = Documentation.addPage(
                new DocEntryBuilder(MekArsMod.MODID, DocumentationRegistry.CRAFTING, item)
                        .withSortNum(SORT_NUM_ENCHANTING_ROOM)
                        .withIntroPageNoIncrement(
                                Component.translatable("mekars.doc.enchanting.intro",
                                        Component.translatable("mekars.doc.enchanting.slot.input"),
                                        Component.translatable("mekars.doc.enchanting.slot.extra"),
                                        Component.translatable("mekars.doc.enchanting.slot.output")),
                                itemName(item),
                                new ItemStack(item))
                        .withTextPage(Component.translatable("mekars.doc.enchanting.automation"))
                        // 工作台版：配方 id 与物品 id 相同
                        .withCraftingPages(item)
                        // 奥数台座版：配方 id 与物品 id 不同，显式指定
                        .withCraftingPages(rl("source_enchanting_room_from_platform"), item));
        relatedToArs(entry, "enchanting_apparatus");
        return entry;
    }

    /** 四档附魔工厂：总览 + 四档一览 + 四张升级配方。 */
    private static void addEnchantingFactoriesEntry(DocEntry room) {
        addFactoriesEntry("source_enchanting_factories",
                ModBlocks.getSourceEnchantingFactory(FactoryTier.BASIC).asItem(),
                SORT_NUM_ENCHANTING_FACTORIES,
                "mekars.doc.enchanting.factory", "mekars.page.source_enchanting_factories",
                "mekars.doc.enchanting.factory.line",
                tier -> ModBlocks.getSourceEnchantingFactory(tier).asItem(), room,
                ModBlockTypes.SOURCE_ENCHANTING_FACTORY_TIERS);
    }

    /** 四档工厂条目的公共骨架：总览介绍、四档一览页、各档升级配方页与双向关系。 */
    private static void addFactoriesEntry(
            String entryId, Item basic, int sortNum,
            String introKey, String pageTitleKey, String lineKey,
            Function<FactoryTier, ? extends Item> itemForTier,
            DocEntry machine, List<FactoryTier> tiers) {
        DocEntryBuilder builder = new DocEntryBuilder(MekArsMod.MODID, DocumentationRegistry.CRAFTING, entryId)
                .withIcon(basic)
                .withSortNum(sortNum)
                .withIntroPageNoIncrement(
                        Component.translatable(introKey),
                        Component.translatable(pageTitleKey),
                        new ItemStack(basic))
                .withTextPage(factoryTierLines(lineKey, itemForTier, tiers));
        for (FactoryTier tier : tiers) {
            // 升级配方是工作台形状配方，配方 id 与物品 id 相同
            builder.withCraftingPages(itemForTier.apply(tier).asItem());
        }
        DocEntry entry = Documentation.addPage(builder);
        if (machine != null) {
            entry.withRelation(machine.id());
            machine.withRelation(entry.id());
        }
    }

    /**
     * 某一族四档工厂的一览页：一行一档，机器名取物品名（译文里是占位符），改语言后名字自动跟着变。
     *
     * <p>四行挤在同一页（页高只够这么几行），行与行之间用换行分隔。灌注与附魔各用自己的
     * {@code ...factory.line} 键，只差量词（「条灌注配方」/「个附魔配方」）。</p>
     */
    private static Component factoryTierLines(String lineKey, Function<FactoryTier, ? extends Item> items,
                                              List<FactoryTier> tiers) {
        MutableComponent text = Component.empty();
        for (int i = 0; i < tiers.size(); i++) {
            FactoryTier tier = tiers.get(i);
            if (i > 0) {
                text.append("\n");
            }
            text.append(Component.translatable(lineKey,
                    itemName(items.apply(tier)),
                    tier.processes));
        }
        return text;
    }

    private static Component itemName(Item item) {
        return Component.translatable(item.getDescriptionId());
    }

    private static String formatCount(long value) {
        return String.format(Locale.ROOT, "%,d", value);
    }

    private static ResourceLocation rl(String path) {
        return ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, path);
    }

    private static void relatedToArs(DocEntry entry, String arsPath) {
        ResourceLocation id = arsEntry(arsPath);
        if (id != null) {
            entry.withRelation(id);
        }
    }

    /** 挂一条本模组自己的相关页；目标条目不存在就跳过（关系页里的空 id 会在渲染时 NPE）。 */
    private static void relate(DocEntry entry, ResourceLocation id) {
        if (DocumentationRegistry.getEntry(id) != null) {
            entry.withRelation(id);
        }
    }

    /**
     * 查 Ars 自己的条目 id。
     *
     * <p>Ars 用物品的 descriptionId 当条目名，条目 id 形如
     * {@code ars_nouveau:block.ars_nouveau.relay}；这里先按注册名查一次，再按「命名空间 + 路径以 .路径 结尾」兜底，
     * 避免写死那种带点的形式。找不到就返回 null（跳过关系页）——关系页里的空 id 会在渲染时 NPE。</p>
     */
    private static ResourceLocation arsEntry(String path) {
        ResourceLocation exact = ResourceLocation.fromNamespaceAndPath(ARS_NAMESPACE, path);
        if (DocumentationRegistry.getEntry(exact) != null) {
            return exact;
        }
        for (DocEntry entry : DocumentationRegistry.getEntries()) {
            ResourceLocation id = entry.id();
            if (id.getNamespace().equals(ARS_NAMESPACE) && id.getPath().endsWith("." + path)) {
                return id;
            }
        }
        return null;
    }
}
