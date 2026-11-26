package com.jorgen233.mekars.client.doc;

import com.hollingsworth.arsnouveau.api.documentation.ReloadDocumentationEvent;
import com.hollingsworth.arsnouveau.api.documentation.builder.DocEntryBuilder;
import com.hollingsworth.arsnouveau.api.documentation.entry.DocEntry;
import com.hollingsworth.arsnouveau.api.registry.DocumentationRegistry;
import com.hollingsworth.arsnouveau.setup.registry.Documentation;
import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.registry.ModBlocks;
import com.jorgen233.mekars.sourcejar.SourceJarTier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/**
 * 把四档魔源罐写进新生魔艺的「残破的宝典」。
 *
 * <p>入口是 {@link ReloadDocumentationEvent.AddEntries}：Ars 每次登录 / 数据包重载都会在客户端重建文档，
 * 建完自带条目、建搜索索引之前把这个事件 post 到游戏总线，所以这里注册的条目既能显示也能被搜索。
 * 事件只能订阅（Ars 的构造器是 private），文档也只在客户端存在（构建过程要用客户端世界与字体），
 * 因此整个类只挂在 {@link Dist#CLIENT} 上。</p>
 *
 * <p>内容只占「魔源」分类里的一个条目，排序值 {@link #SORT_NUM} 拉到末尾给其他附属模组留空档。
 * 条目内部按档位两页一组：介绍页（带物品图标标题）+ 配方页，四档依次排列，翻页即可看到下一档。</p>
 *
 * <p>配方页不写死材料：{@link DocEntryBuilder#withCraftingPages(net.minecraft.world.level.ItemLike)}
 * 用物品注册名当配方 id，去客户端 {@code RecipeManager} 里查真实的附魔装置配方
 * （本模组的升级配方 id 与物品 id 相同）。整合包改配方后书里会跟着变。</p>
 */
@EventBusSubscriber(modid = MekArsMod.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class MekarsDocumentation {

    /** 条目 id 与条目标题键共用的名字：{@code mekars:source_jars} / {@code mekars.page.source_jars}。 */
    private static final String ENTRY_NAME = "source_jars";

    /** 「魔源」分类里的排序值：Ars 自带条目用 0 / 100，这里远离它们。 */
    private static final int SORT_NUM = 7400;

    private MekarsDocumentation() {
    }

    @SubscribeEvent
    public static void onAddEntries(ReloadDocumentationEvent.AddEntries event) {
        DocEntryBuilder builder = new DocEntryBuilder(MekArsMod.MODID, DocumentationRegistry.SOURCE, ENTRY_NAME)
                .withIcon(ModBlocks.getSourceJar(SourceJarTier.BASIC).asItem())
                .withSortNum(SORT_NUM);

        for (SourceJarTier tier : SourceJarTier.values()) {
            Item item = ModBlocks.getSourceJar(tier).asItem();
            builder.withIntroPageNoIncrement(
                            MekArsMod.MODID + ".page." + tier.id(),
                            item.getDescriptionId(),
                            new ItemStack(item))
                    .withCraftingPages(item);
        }

        DocEntry entry = Documentation.addPage(builder);
        ResourceLocation arsSourceJar = arsSourceJarPage();
        if (arsSourceJar != null) {
            entry.withRelation(arsSourceJar);
        }
    }

    /**
     * 找 Ars 自己的源罐条目，用来挂「相关条目」页。
     *
     * <p>Ars 用物品的 descriptionId 当条目名，条目 id 形如
     * {@code ars_nouveau:block.ars_nouveau.source_jar}，这里按命名空间 + 路径尾部匹配，避免写死这种带点的 id。
     * 找不到就返回 null（跳过关系页）——关系页里的空 id 会在渲染时 NPE。</p>
     */
    private static ResourceLocation arsSourceJarPage() {
        for (DocEntry entry : DocumentationRegistry.getEntries()) {
            ResourceLocation id = entry.id();
            if (id.getNamespace().equals("ars_nouveau") && id.getPath().endsWith("source_jar")) {
                return id;
            }
        }
        return null;
    }
}