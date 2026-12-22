package com.jorgen233.mekars.client.jei;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.client.SourceFormat;
import com.jorgen233.mekars.machine.converter.ConverterSourceValues.Channel;
import mekanism.client.gui.GuiUtils;
import mekanism.client.gui.GuiUtils.TilingDirection;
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
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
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
public class SourceConversionRecipeCategory implements IRecipeCategory<SourceConversionJeiRecipe> {

    /** JEI 侧类别标识（只用于配方查看器，不进原版注册表）。 */
    public static final RecipeType<SourceConversionJeiRecipe> TYPE = new RecipeType<>(
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "source_conversion"), SourceConversionJeiRecipe.class);

    /**
     * 物品直接转化为魔源的类别标识。
     *
     * <p>id 选用 {@code chemical_conversion}：JEI 没有保存过类别顺序时，会按 RecipeType id 默认排在
     * {@code mekars:imbuement} 和 {@code mekars:source_conversion} 前面。已经保存过类别顺序的客户端
     * 仍会由 JEI 把新类别追加到末尾，本模组不改写玩家的类别排序。</p>
     */
    public static final RecipeType<SourceConversionJeiRecipe> DIRECT_TYPE = new RecipeType<>(
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "chemical_conversion"),
            SourceConversionJeiRecipe.class);

    /** 类别尺寸：176×62，高度与 Mek 的化学氧化机配方页一致。 */
    private static final int WIDTH = 176;
    private static final int HEIGHT = 62;

    /** 输入槽（JEI 槽坐标 = 物品位置，槽底纹从 -1 开始画）。 */
    private static final int INPUT_X = 21;
    private static final int INPUT_Y = 24;
    private static final int SLOT_SIZE = 18;
    private static final int SLOT_OFFSET = -1;

    /** 白色长箭头（{@code ProgressType.LARGE_RIGHT}，48×8，贴图三行：空 / 填充 / 警告填充）。 */
    private static final int ARROW_X = 64;
    private static final int ARROW_Y = 28;
    private static final int ARROW_WIDTH = 48;
    private static final int ARROW_HEIGHT = 8;

    /** 魔源表：元素 18×60，内腔 16×58（{@code GaugeType.STANDARD}）。 */
    private static final int GAUGE_X = 136;
    private static final int GAUGE_Y = 1;
    private static final int GAUGE_WIDTH = 16;
    private static final int GAUGE_HEIGHT = 58;

    /** 左下角「来源」文本的起点；62 高时魔源表占满右下角，文本只能放在左侧。 */
    private static final int ORIGIN_X = 5;
    private static final int ORIGIN_Y = HEIGHT - 10;
    private static final int TEXT_COLOR = 0x404040;

    /** 箭头的循环填充周期：1 秒走满一圈。 */
    private static final long ARROW_CYCLE_MS = 1000L;

    private static final ResourceLocation ARROW_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/progress/large_right.png");
    private static final ResourceLocation SLOT_INPUT =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/slot/input.png");
    /** 蓝框表的底纹（9 宫格，边宽 2）。 */
    private static final ResourceLocation GAUGE_FRAME =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/gauge/blue.png");
    /** 带刻度的表盘（压在内容物之上）。 */
    private static final ResourceLocation GAUGE_OVERLAY =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/gauge/standard.png");
    /** 新生魔艺的魔源贴图（与机器里的魔源表同一张）。 */
    private static final ResourceLocation MANA_STILL =
            ResourceLocation.fromNamespaceAndPath("ars_nouveau", "block/mana_still");

    private final RecipeType<SourceConversionJeiRecipe> recipeType;
    private final Component title;
    private final IDrawable icon;
    /** 直接转化页：箭头始终满格，且不会画出来源文字（配方渠道为 FIXED）。 */
    private final boolean directConversion;
    private final IDrawable inputSlot;
    @Nullable
    private TextureAtlasSprite manaSprite;

    public SourceConversionRecipeCategory(IGuiHelper helper, RecipeType<SourceConversionJeiRecipe> recipeType,
                                          Component title, ItemStack iconStack, boolean directConversion) {
        this.recipeType = recipeType;
        this.title = title;
        this.icon = helper.createDrawableItemStack(iconStack);
        this.directConversion = directConversion;
        // 18×18 的槽贴图必须显式声明尺寸，否则 JEI 按 256×256 图集算 UV，只会采到左上角几个像素
        this.inputSlot = helper.drawableBuilder(SLOT_INPUT, 0, 0, SLOT_SIZE, SLOT_SIZE)
                .setTextureSize(SLOT_SIZE, SLOT_SIZE)
                .build();
    }

    @NotNull
    @Override
    public RecipeType<SourceConversionJeiRecipe> getRecipeType() {
        return recipeType;
    }

    @NotNull
    @Override
    public Component getTitle() {
        return title;
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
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
    public ResourceLocation getRegistryName(@NotNull SourceConversionJeiRecipe recipe) {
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
    public void setRecipe(@NotNull IRecipeLayoutBuilder builder, @NotNull SourceConversionJeiRecipe recipe,
                          @NotNull IFocusGroup focuses) {
        builder.addInputSlot(INPUT_X, INPUT_Y)
                .setBackground(inputSlot, SLOT_OFFSET, SLOT_OFFSET)
                .addItemStacks(recipe.inputs());
    }

    @Override
    public void draw(@NotNull SourceConversionJeiRecipe recipe, @NotNull IRecipeSlotsView slots,
                     @NotNull GuiGraphics graphics, double mouseX, double mouseY) {
        drawArrow(graphics);
        drawGauge(graphics);
        drawOrigin(recipe, graphics);
    }

    /** 左下角「来源」：只给火山、菌丝魔源通道收录的配方显示，渠道名复用 Ars 的方块译名。 */
    private static void drawOrigin(SourceConversionJeiRecipe recipe, GuiGraphics graphics) {
        Component channelTitle = channelTitle(recipe.channel());
        if (channelTitle == null) {
            return;
        }
        var font = Minecraft.getInstance().font;
        Component origin = Component.translatable("mekars.jei.source_conversion.origin", channelTitle);
        graphics.drawString(font, origin, ORIGIN_X, ORIGIN_Y, TEXT_COLOR, false);
    }

    @Nullable
    private static Component channelTitle(Channel channel) {
        return switch (channel) {
            case VOLCANIC -> Component.translatable("block.ars_nouveau.volcanic_sourcelink");
            case MYCELIAL -> Component.translatable("block.ars_nouveau.mycelial_sourcelink");
            case FIXED -> null;
        };
    }

    /** 魔源表：蓝框底纹 → 魔源贴图平铺 → 带刻度的表盘。 */
    private void drawGauge(GuiGraphics graphics) {
        GuiUtils.renderExtendedTexture(graphics, GAUGE_FRAME, 2, 2,
                GAUGE_X, GAUGE_Y, GAUGE_WIDTH + 2, GAUGE_HEIGHT + 2);
        // 平铺的 y 起点永远是被填区域的底边，所以从内腔底部往上铺
        GuiUtils.drawTiledSprite(graphics, GAUGE_X + 1, GAUGE_Y + 1 + GAUGE_HEIGHT, 0,
                GAUGE_WIDTH, GAUGE_HEIGHT, manaSprite(), 16, 16, 0, TilingDirection.UP_RIGHT);
        graphics.blit(GAUGE_OVERLAY, GAUGE_X + 1, GAUGE_Y + 1, 0.0F, 0.0F,
                GAUGE_WIDTH, GAUGE_HEIGHT, GAUGE_WIDTH, GAUGE_HEIGHT);
    }

    private TextureAtlasSprite manaSprite() {
        if (manaSprite == null) {
            manaSprite = Minecraft.getInstance()
                    .getTextureAtlas(TextureAtlas.LOCATION_BLOCKS)
                    .apply(MANA_STILL);
        }
        return manaSprite;
    }

    /** 白色长箭头：先画空箭头，再按比例把填充行贴上去；直接转化页始终满格，提炼页按时间循环。 */
    private void drawArrow(GuiGraphics graphics) {
        graphics.blit(ARROW_TEXTURE, ARROW_X, ARROW_Y, 0.0F, 0.0F,
                ARROW_WIDTH, ARROW_HEIGHT, ARROW_WIDTH, ARROW_HEIGHT * 3);
        int filled = (int) ((directConversion ? 1.0F : arrowProgress()) * ARROW_WIDTH);
        if (filled > 0) {
            graphics.blit(ARROW_TEXTURE, ARROW_X, ARROW_Y, 0.0F, (float) ARROW_HEIGHT,
                    filled, ARROW_HEIGHT, ARROW_WIDTH, ARROW_HEIGHT * 3);
        }
    }

    private static float arrowProgress() {
        return (System.currentTimeMillis() % ARROW_CYCLE_MS) / (float) ARROW_CYCLE_MS;
    }

    /** 悬停魔源表时给出折算值：默认显示缩写，按住 SHIFT 显示精确整数。 */
    @Override
    public void getTooltip(@NotNull ITooltipBuilder tooltip, @NotNull SourceConversionJeiRecipe recipe,
                           @NotNull IRecipeSlotsView slots, double mouseX, double mouseY) {
        if (recipe.source().signum() > 0 && isOver(mouseX, mouseY, GAUGE_X, GAUGE_Y, GAUGE_WIDTH + 2, GAUGE_HEIGHT + 2)) {
            if (Screen.hasShiftDown()) {
                tooltip.add(Component.translatable("mekars.jei.source", recipe.source().toString()));
            } else {
                tooltip.add(Component.translatable("mekars.jei.source", SourceFormat.of(recipe.source())));
            }
        }
    }

    private static boolean isOver(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
