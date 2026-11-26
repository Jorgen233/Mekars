package com.jorgen233.mekars.client.doc;

import com.hollingsworth.arsnouveau.api.documentation.ReloadDocumentationEvent;
import com.hollingsworth.arsnouveau.api.documentation.builder.DocEntryBuilder;
import com.hollingsworth.arsnouveau.api.documentation.entry.DocEntry;
import com.hollingsworth.arsnouveau.api.registry.DocumentationRegistry;
import com.hollingsworth.arsnouveau.setup.registry.Documentation;
import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.registry.ModBlocks;
import com.jorgen233.mekars.relay.RelayKind;
import com.jorgen233.mekars.relay.RelayTier;
import com.jorgen233.mekars.sourcejar.SourceJarTier;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.Locale;

/**
 * 把魔源罐与魔源中转器写进新生魔艺的「残破的宝典」。
 *
 * <p>入口是 {@link ReloadDocumentationEvent.AddEntries}：Ars 每次登录 / 数据包重载都会在客户端重建文档，
 * 建完自带条目、建搜索索引之前把这个事件 post 到游戏总线，所以这里注册的条目既能显示也能被搜索。
 * 事件只能订阅（Ars 的构造器是 private），文档也只在客户端存在（构建过程要用客户端世界与字体），
 * 因此整个类只挂在 {@link Dist#CLIENT} 上。</p>
 *
 * <p>内容都放进 Ars 自带的「魔源」分类（{@link DocumentationRegistry#SOURCE}），只加 6 个条目：
 * 魔源罐升级 + 五类中转器升级，排序值 7400 起，远离 Ars 自带的 0 / 100，给其他附属模组留空档。
 * 每个条目内部按档位两页一组：介绍页（带物品图标标题）+ 配方页，四档依次排列，翻页即可看到下一档。</p>
 *
 * <p>配方页不写死材料：{@link DocEntryBuilder#withCraftingPages(net.minecraft.world.level.ItemLike)}
 * 用物品注册名当配方 id，去客户端 {@code RecipeManager} 里查真实的附魔装置配方
 * （本模组的升级配方 id 与物品 id 相同）。整合包改配方后书里会跟着变。</p>
 */
@EventBusSubscriber(modid = MekArsMod.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class MekarsDocumentation {

    private static final String ARS_NAMESPACE = "ars_nouveau";

    /** 「魔源」分类里的排序值：Ars 自带条目用 0 / 100，这里远离它们。 */
    private static final int SORT_NUM_JARS = 7400;

    /** 五类中转器依次排 7401–7405，顺序取 {@link RelayKind} 的声明顺序。 */
    private static final int SORT_NUM_RELAYS = 7401;

    private MekarsDocumentation() {
    }

    @SubscribeEvent
    public static void onAddEntries(ReloadDocumentationEvent.AddEntries event) {
        addSourceJarEntry();
        for (RelayKind kind : RelayKind.values()) {
            addRelayEntry(kind);
        }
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
                            Component.translatable(item.getDescriptionId()),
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
                            Component.translatable(item.getDescriptionId()),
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
                String.format(Locale.ROOT, "%,d", kind.value(tier)));

        text.append("\n").append(Component.translatable(
                kind == RelayKind.WARP ? "mekars.doc.relay.behavior_warp" : "mekars.doc.relay.behavior",
                Component.translatable("mekars.doc.kind." + kind.id())));

        if (kind != RelayKind.RELAY) {
            text.append("\n").append(Component.translatable(
                    "mekars.doc.relay.from",
                    Component.translatable(ModBlocks.getRelay(RelayKind.RELAY, tier).asItem().getDescriptionId())));
        }

        text.append("\n").append(Component.translatable("mekars.doc.relay.wrench"));
        return text;
    }

    /** Ars 侧对应中转器页面的路径（Ars 的注册名里，四类都带 {@code relay_} 前缀）。 */
    private static String arsRelayId(RelayKind kind) {
        return kind == RelayKind.RELAY ? "relay" : "relay_" + kind.id();
    }

    private static void relatedToArs(DocEntry entry, String arsPath) {
        ResourceLocation id = arsEntry(arsPath);
        if (id != null) {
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