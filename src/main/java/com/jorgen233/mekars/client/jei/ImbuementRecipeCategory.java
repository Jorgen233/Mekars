package com.jorgen233.mekars.client.jei;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.client.SourceFormat;
import com.jorgen233.mekars.machine.source.SourceItems;
import com.jorgen233.mekars.registry.ModBlocks;
import mekanism.client.gui.GuiUtils;
import mekanism.client.gui.GuiUtils.TilingDirection;
import mezz.jei.api.constants.VanillaTypes;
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
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * JEI 的「魔源灌注」配方页。
 *
 * <p>布局与配色沿用机器的 GUI：左侧魔源条 + 黄色魔源槽（{@code SlotType.EXTRA}）、中间红框输入 →
 * Mek 的进度箭头 → 蓝框输出、右侧绿框电力槽 + 能量条，最下面一行是基座槽（灰框，与机器界面同坐标）。</p>
 *
 * <p>魔源条用新生魔艺的魔源贴图平铺（与发电机里的魔源表同一张），能量条用 Mek 的 FE 绿纹理，
 * 两条底纹都是 Mek 的 {@code gui/bar/base.png}，观感与机器界面一致。</p>
 *
 * <p>不放的：魔源消耗不做常驻文字，悬停左侧魔源条时用 tooltip 给出；电力槽只是装饰，没有交互；
 * 处理时间不显示（Mek 自己的配方页也不显示，时间属于机器配置而不是配方属性）。</p>
 *
 * <p>基座用 {@link RecipeIngredientRole#CATALYST}：机器里不消耗，语义是催化剂，顺带让"对基座物品按 U"
 * 能反查到需要它的配方。</p>
 */
public class ImbuementRecipeCategory implements IRecipeCategory<ImbuementJeiRecipe> {

    /** JEI 侧类别标识（只用于配方查看器，不进原版注册表）。 */
    public static final RecipeType<ImbuementJeiRecipe> TYPE = new RecipeType<>(
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "imbuement"), ImbuementJeiRecipe.class);

    /** 与机器的 GUI 同一套坐标：176 宽的主行 + 基座行，高 94。 */
    private static final int WIDTH = 176;
    private static final int HEIGHT = 94;

    private static final int BAR_X = 7;
    private static final int BAR_Y = 15;
    private static final int BAR_WIDTH = 4;
    private static final int BAR_HEIGHT = 52;
    private static final int ENERGY_BAR_X = 164;

    private static final int SOURCE_SLOT_X = 17;
    private static final int POWER_SLOT_X = 143;
    private static final int SLOT_Y = 35;
    private static final int SLOT_SIZE = 18;

    private static final int INPUT_X = 51;
    private static final int OUTPUT_X = 109;
    private static final int IO_Y = 43;

    /** Mek 的进度箭头：{@code ProgressType.RIGHT}，32×8，贴图三行（空 / 填充 / 警告填充）。 */
    private static final int ARROW_X = 72;
    private static final int ARROW_Y = 47;
    private static final int ARROW_WIDTH = 32;
    private static final int ARROW_HEIGHT = 8;

    /** 基座行：与机器 GUI 的基座行同坐标（首格 9、步长 20）。 */
    private static final int PEDESTAL_X = 9;
    private static final int PEDESTAL_Y = 72;
    private static final int PEDESTAL_STEP = 20;

    /** 箭头的循环填充周期：1 秒走满一圈。 */
    private static final long ARROW_CYCLE_MS = 1000L;

    /**
     * 槽底贴图的偏移。
     *
     * <p>JEI 的槽坐标是「物品位置」，18×18 的槽底要从 -1 开始画，物品才会落在槽内而不是压在左边框上。</p>
     */
    private static final int SLOT_OFFSET = -1;

    private static final ResourceLocation ARROW_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/progress/right.png");
    private static final ResourceLocation BAR_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/bar/base.png");
    /** Mek 的 FE 能量条填充纹理（4×52，自带明暗分段）。 */
    private static final ResourceLocation ENERGY_FILL =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/bar/vertical_power.png");
    private static final ResourceLocation SLOT_INPUT =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/slot/input.png");
    private static final ResourceLocation SLOT_OUTPUT =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/slot/output.png");
    private static final ResourceLocation SLOT_EXTRA =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/slot/extra.png");
    private static final ResourceLocation SLOT_NORMAL =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/slot/normal.png");
    private static final ResourceLocation SLOT_POWER =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/slot/power.png");
    private static final ResourceLocation SLOT_OVERLAY_POWER =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/slot/overlay_power.png");
    /** 新生魔艺的魔源贴图（与发电机魔源表同一张）。 */
    private static final ResourceLocation MANA_STILL =
            ResourceLocation.fromNamespaceAndPath("ars_nouveau", "block/mana_still");

    private final IDrawable icon;
    private final IDrawable inputSlot;
    private final IDrawable outputSlot;
    private final IDrawable extraSlot;
    private final IDrawable normalSlot;
    private final IDrawable powerSlot;
    @Nullable
    private TextureAtlasSprite manaSprite;

    public ImbuementRecipeCategory(IGuiHelper helper) {
        this.icon = helper.createDrawableItemStack(new ItemStack(ModBlocks.IMBUEMENT_MACHINE.get()));
        this.inputSlot = slotDrawable(helper, SLOT_INPUT);
        this.outputSlot = slotDrawable(helper, SLOT_OUTPUT);
        this.extraSlot = slotDrawable(helper, SLOT_EXTRA);
        this.normalSlot = slotDrawable(helper, SLOT_NORMAL);
        this.powerSlot = slotDrawable(helper, SLOT_POWER);
    }

    /**
     * 取一张 18×18 的 Mek 槽贴图。
     *
     * <p>必须显式声明贴图尺寸：JEI 的 {@code createDrawable} 默认按 256×256 的图集算 UV，
     * 用在我们这种小图上只会采到左上角几个像素，拉伸后整格都变成描边色。</p>
     */
    private static IDrawable slotDrawable(IGuiHelper helper, ResourceLocation texture) {
        return helper.drawableBuilder(texture, 0, 0, SLOT_SIZE, SLOT_SIZE)
                .setTextureSize(SLOT_SIZE, SLOT_SIZE)
                .build();
    }

    @NotNull
    @Override
    public RecipeType<ImbuementJeiRecipe> getRecipeType() {
        return TYPE;
    }

    @NotNull
    @Override
    public Component getTitle() {
        return Component.translatable("mekars.jei.imbuement");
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

    /** 配方原 id，JEI 用它保存收藏并在重建配方后反查。 */
    @NotNull
    @Override
    public ResourceLocation getRegistryName(@NotNull ImbuementJeiRecipe recipe) {
        return recipe.id();
    }

    @Override
    public void setRecipe(@NotNull IRecipeLayoutBuilder builder, @NotNull ImbuementJeiRecipe recipe, @NotNull IFocusGroup focuses) {
        builder.addInputSlot(INPUT_X, IO_Y)
                .setBackground(inputSlot, SLOT_OFFSET, SLOT_OFFSET)
                .addItemStacks(recipe.inputs());
        builder.addOutputSlot(OUTPUT_X, IO_Y)
                .setBackground(outputSlot, SLOT_OFFSET, SLOT_OFFSET)
                .addIngredient(VanillaTypes.ITEM_STACK, recipe.output());
        // 魔源槽：把标签里所有能注入魔源的物品都塞进去，JEI 会自动轮询展示（与 Mek 的化学品输入槽一样）
        List<ItemStack> sourceItems = SourceItems.representatives();
        if (!sourceItems.isEmpty()) {
            builder.addSlot(RecipeIngredientRole.CATALYST, SOURCE_SLOT_X, SLOT_Y)
                    .setBackground(extraSlot, SLOT_OFFSET, SLOT_OFFSET)
                    .addItemStacks(sourceItems);
        }
        List<List<ItemStack>> pedestals = recipe.pedestals();
        for (int i = 0; i < Math.min(pedestals.size(), ImbuementJeiRecipe.MAX_PEDESTALS); i++) {
            List<ItemStack> stacks = pedestals.get(i);
            if (stacks.isEmpty()) {
                continue;
            }
            builder.addSlot(RecipeIngredientRole.CATALYST, PEDESTAL_X + i * PEDESTAL_STEP, PEDESTAL_Y)
                    .setBackground(normalSlot, SLOT_OFFSET, SLOT_OFFSET)
                    .addItemStacks(stacks)
                    .addRichTooltipCallback((view, tooltip) ->
                            tooltip.add(Component.translatable("mekars.jei.not_consumed")));
        }
    }

    @Override
    public void draw(@NotNull ImbuementJeiRecipe recipe, @NotNull IRecipeSlotsView slots,
                     @NotNull GuiGraphics graphics, double mouseX, double mouseY) {
        // 魔源条：Mek 的凹槽底纹 + 新生魔艺的魔源贴图平铺（动态流动，与发电机里的魔源表同一张）
        drawBarFrame(graphics, BAR_X, BAR_Y);
        drawMana(graphics, BAR_X + 1, BAR_Y + 1);
        // 能量条：同一张底纹 + Mek 自带的 FE 绿纹理
        drawBarFrame(graphics, ENERGY_BAR_X, BAR_Y);
        graphics.blit(ENERGY_FILL, ENERGY_BAR_X + 1, BAR_Y + 1, 0, 0, BAR_WIDTH, BAR_HEIGHT, BAR_WIDTH, BAR_HEIGHT);
        // 电力槽：绿框 + Mek 的闪电叠层（SlotType.POWER + SlotOverlay.POWER），纯装饰
        powerSlot.draw(graphics, POWER_SLOT_X + SLOT_OFFSET, SLOT_Y + SLOT_OFFSET);
        graphics.blit(SLOT_OVERLAY_POWER, POWER_SLOT_X + SLOT_OFFSET, SLOT_Y + SLOT_OFFSET, 0, 0,
                SLOT_SIZE, SLOT_SIZE, SLOT_SIZE, SLOT_SIZE);
        drawArrow(graphics);
    }

    /** Mek 的条底纹：9 宫格拉伸，长宽各留 1px 给内侧内容。 */
    private static void drawBarFrame(GuiGraphics graphics, int x, int y) {
        GuiUtils.renderExtendedTexture(graphics, BAR_TEXTURE, 2, 2, x, y, BAR_WIDTH + 2, BAR_HEIGHT + 2);
    }

    /**
     * 把魔源贴图平铺进条的内部（满格）。
     *
     * <p>{@code GuiUtils.drawTiledSprite} 是**从 y 起点向上**铺的，所以起点要给条的底边，
     * 否则整块贴图会跑到条的正上方去。</p>
     */
    private void drawMana(GuiGraphics graphics, int x, int y) {
        GuiUtils.drawTiledSprite(graphics, x, y + BAR_HEIGHT, 0, BAR_WIDTH, BAR_HEIGHT,
                manaSprite(), 16, 16, 0, TilingDirection.UP_RIGHT);
    }

    private TextureAtlasSprite manaSprite() {
        if (manaSprite == null) {
            manaSprite = Minecraft.getInstance()
                    .getTextureAtlas(TextureAtlas.LOCATION_BLOCKS)
                    .apply(MANA_STILL);
        }
        return manaSprite;
    }

    /** Mek 的进度箭头：先画空箭头，再按时间比例把填充行贴上去，循环 0→1。 */
    private static void drawArrow(GuiGraphics graphics) {
        graphics.blit(ARROW_TEXTURE, ARROW_X, ARROW_Y, 0.0F, 0.0F,
                ARROW_WIDTH, ARROW_HEIGHT, ARROW_WIDTH, ARROW_HEIGHT * 3);
        int filled = (int) (arrowProgress() * ARROW_WIDTH);
        if (filled > 0) {
            graphics.blit(ARROW_TEXTURE, ARROW_X, ARROW_Y, 0.0F, (float) ARROW_HEIGHT,
                    filled, ARROW_HEIGHT, ARROW_WIDTH, ARROW_HEIGHT * 3);
        }
    }

    private static float arrowProgress() {
        return (System.currentTimeMillis() % ARROW_CYCLE_MS) / (float) ARROW_CYCLE_MS;
    }

    /** 悬停左侧魔源条时给出单次消耗：默认显示缩写，按住 SHIFT 显示精确整数。 */
    @Override
    public void getTooltip(@NotNull ITooltipBuilder tooltip, @NotNull ImbuementJeiRecipe recipe,
                           @NotNull IRecipeSlotsView slots, double mouseX, double mouseY) {
        if (recipe.source() > 0 && isOver(mouseX, mouseY, BAR_X - 2, BAR_Y, BAR_WIDTH + 4, BAR_HEIGHT)) {
            String source = Screen.hasShiftDown()
                    ? Integer.toString(recipe.source())
                    : SourceFormat.of(recipe.source());
            tooltip.add(Component.translatable("mekars.jei.source", source));
        }
    }

    private static boolean isOver(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
