package com.jorgen233.mekars.client.jei;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.client.recipeviewer.RecipeViewerDrawables;
import com.jorgen233.mekars.client.recipeviewer.RecipeViewerRender;
import com.jorgen233.mekars.client.recipeviewer.SourceConversionRecipeLayout;
import com.jorgen233.mekars.client.recipeviewer.SourceConversionRecipeSnapshot;
import com.jorgen233.mekars.machine.converter.ConverterSourceValues.Channel;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * JEI 的「魔源提炼」与「物品转化为魔源」配方页。
 *
 * <p>两种页面共用同一套版面（照 Mek 化学氧化机的配方页）：左侧红框输入槽、中间白色长箭头、
 * 右侧蓝框竖向魔源表，类别框 176×62。魔源表的三层画法与机器里一致：先 9 宫格拉伸蓝框底纹
 * （{@code gui/gauge/blue.png}），再用新生魔艺的魔源贴图平铺内腔，最后压上带刻度的表盘
 * （{@code gui/gauge/standard.png}）。折算值放在悬停 tooltip 里。</p>
 *
 * <p>「魔源提炼」用 {@link #TYPE}，收录魔源提炼机能加工的物品，按渠道显示来源并给同值物品分组；
 * 「物品转化为魔源」用 {@link #DIRECT_TYPE}，只列 {@code SourceSlot} 能整件折算的物品，
 * 没有来源和分组，箭头画满格表示直接转化无需加工。</p>
 */
public class SourceConversionRecipeCategory implements IRecipeCategory<SourceConversionRecipeSnapshot> {

    /** JEI 侧类别标识（只用于配方查看器，不进原版注册表）。 */
    public static final RecipeType<SourceConversionRecipeSnapshot> TYPE = new RecipeType<>(
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "source_conversion"),
            SourceConversionRecipeSnapshot.class);

    /**
     * 物品直接转化为魔源的类别标识。
     *
     * <p>id 选用 {@code chemical_conversion}：JEI 没有保存过类别顺序时，会按 RecipeType id 默认排在
     * {@code mekars:imbuement} 和 {@code mekars:source_conversion} 前面。已经保存过类别顺序的客户端
     * 仍会由 JEI 把新类别追加到末尾，本模组不改写玩家的类别排序。</p>
     */
    public static final RecipeType<SourceConversionRecipeSnapshot> DIRECT_TYPE = new RecipeType<>(
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "chemical_conversion"),
            SourceConversionRecipeSnapshot.class);

    private final RecipeType<SourceConversionRecipeSnapshot> recipeType;
    private final Component title;
    private final IDrawable icon;
    /** 直接转化页：箭头始终满格，且不会画出来源文字（配方渠道为 FIXED）。 */
    private final boolean directConversion;
    private final IDrawable inputSlot;

    public SourceConversionRecipeCategory(IGuiHelper helper, RecipeType<SourceConversionRecipeSnapshot> recipeType,
                                          Component title, ItemStack iconStack, boolean directConversion) {
        this.recipeType = recipeType;
        this.title = title;
        this.icon = helper.createDrawableItemStack(iconStack);
        this.directConversion = directConversion;
        this.inputSlot = JeiDrawables.slot(helper, RecipeViewerDrawables.SLOT_INPUT);
    }

    @NotNull
    @Override
    public RecipeType<SourceConversionRecipeSnapshot> getRecipeType() {
        return recipeType;
    }

    @NotNull
    @Override
    public Component getTitle() {
        return title;
    }

    @Override
    public int getWidth() {
        return SourceConversionRecipeLayout.WIDTH;
    }

    @Override
    public int getHeight() {
        return SourceConversionRecipeLayout.HEIGHT;
    }

    @NotNull
    @Override
    public IDrawable getIcon() {
        return icon;
    }

    /**
     * 配方的稳定 id。本页配方是运行时从物品属性算出的快照，没有原版配方 id，
     * 单条用物品注册 id 作为身份，多候选分组用渠道和魔源值组成的 id 作为身份；
     * JEI 的收藏按这个 id 保存，重建配方后再按它反查。
     */
    @Nullable
    @Override
    public ResourceLocation getRegistryName(@NotNull SourceConversionRecipeSnapshot recipe) {
        if (recipe.inputs().isEmpty() || recipe.inputs().getFirst().isEmpty()) {
            return null;
        }
        if (recipe.inputs().size() < 2 || recipe.channel() == Channel.FIXED) {
            return BuiltInRegistries.ITEM.getKey(recipe.inputs().getFirst().getItem());
        }
        String path = "source_conversion/group/" + recipe.channel().name().toLowerCase(Locale.ROOT)
                + "/" + recipe.source();
        return ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, path);
    }

    @Override
    public void setRecipe(@NotNull IRecipeLayoutBuilder builder, @NotNull SourceConversionRecipeSnapshot recipe,
                          @NotNull IFocusGroup focuses) {
        builder.addInputSlot(SourceConversionRecipeLayout.INPUT_X, SourceConversionRecipeLayout.INPUT_Y)
                .setBackground(inputSlot, RecipeViewerDrawables.SLOT_OFFSET, RecipeViewerDrawables.SLOT_OFFSET)
                .addItemStacks(recipe.inputs());
    }

    @Override
    public void draw(@NotNull SourceConversionRecipeSnapshot recipe, @NotNull IRecipeSlotsView slots,
                     @NotNull GuiGraphics graphics, double mouseX, double mouseY) {
        drawArrow(graphics);
        RecipeViewerRender.drawGauge(graphics, SourceConversionRecipeLayout.GAUGE_X,
                SourceConversionRecipeLayout.GAUGE_Y, SourceConversionRecipeLayout.GAUGE_WIDTH,
                SourceConversionRecipeLayout.GAUGE_HEIGHT);
        drawOrigin(recipe, graphics);
    }

    /** 左下角「来源」：只给火山、菌丝魔源通道收录的配方显示，渠道名复用 Ars 的方块译名。 */
    private static void drawOrigin(SourceConversionRecipeSnapshot recipe, GuiGraphics graphics) {
        Component channelTitle = channelTitle(recipe.channel());
        if (channelTitle == null) {
            return;
        }
        var font = Minecraft.getInstance().font;
        Component origin = Component.translatable("mekars.jei.origin", channelTitle);
        graphics.drawString(font, origin, SourceConversionRecipeLayout.ORIGIN_X,
                SourceConversionRecipeLayout.ORIGIN_Y, SourceConversionRecipeLayout.TEXT_COLOR, false);
    }

    @Nullable
    private static Component channelTitle(Channel channel) {
        return switch (channel) {
            case VOLCANIC -> Component.translatable("block.ars_nouveau.volcanic_sourcelink");
            case MYCELIAL -> Component.translatable("block.ars_nouveau.mycelial_sourcelink");
            case FIXED -> null;
        };
    }

    /** 白色长箭头：先画空箭头，再按比例把填充行贴上去；直接转化页始终满格，提炼页按时间循环。 */
    private void drawArrow(GuiGraphics graphics) {
        RecipeViewerDrawables.drawArrow(graphics, RecipeViewerDrawables.ARROW_LARGE_RIGHT,
                SourceConversionRecipeLayout.ARROW_X, SourceConversionRecipeLayout.ARROW_Y,
                SourceConversionRecipeLayout.ARROW_WIDTH, SourceConversionRecipeLayout.ARROW_HEIGHT,
                directConversion ? 1.0F : RecipeViewerDrawables.cycleProgress());
    }

    /** 悬停魔源表时给出折算值：默认显示缩写，按住 SHIFT 显示精确整数。 */
    @Override
    public void getTooltip(@NotNull ITooltipBuilder tooltip, @NotNull SourceConversionRecipeSnapshot recipe,
                           @NotNull IRecipeSlotsView slots, double mouseX, double mouseY) {
        if (recipe.source().signum() > 0
                && RecipeViewerDrawables.isOver(mouseX, mouseY,
                        SourceConversionRecipeLayout.GAUGE_X, SourceConversionRecipeLayout.GAUGE_Y,
                        SourceConversionRecipeLayout.GAUGE_WIDTH + 2, SourceConversionRecipeLayout.GAUGE_HEIGHT + 2)) {
            tooltip.add(Component.translatable("mekars.jei.source",
                    RecipeViewerDrawables.tooltipNumber(recipe.source())));
        }
    }
}
