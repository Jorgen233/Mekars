package com.jorgen233.mekars.client.jei;

import com.hollingsworth.arsnouveau.setup.registry.ItemsRegistry;
import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.registry.ModBlocks;
import mekanism.client.gui.GuiUtils;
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
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * JEI 的「魔源灌注」配方页。
 *
 * <p>布局与配色全部沿用机器的 GUI：左侧魔源条 + 黄色魔源槽（{@code SlotType.EXTRA}）、中间红框输入 →
 * Mek 的进度箭头 → 蓝框输出、右侧绿框电力槽 + 能量条，最下面一行是基座槽（灰框，与机器界面同坐标）。</p>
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

    private static final ResourceLocation ARROW_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/progress/right.png");
    /** Mek 的条底纹（与机器界面里 {@code GuiBar} 用的是同一张）。 */
    private static final ResourceLocation BAR_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/bar/base.png");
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

    private static final int SOURCE_COLOR = 0xFF8A4FD0;
    private static final int ENERGY_COLOR = 0xFF3FBF5F;
    private static final int BOLT_COLOR = 0xFF1E1E1E;

    private final IDrawable icon;
    private final IDrawable inputSlot;
    private final IDrawable outputSlot;
    private final IDrawable extraSlot;
    private final IDrawable normalSlot;
    private final IDrawable powerSlot;
    private final ItemStack sourceIcon;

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

    public ImbuementRecipeCategory(IGuiHelper helper) {
        this.icon = helper.createDrawableItemStack(new ItemStack(ModBlocks.IMBUEMENT_MACHINE.get()));
        this.inputSlot = slotDrawable(helper, SLOT_INPUT);
        this.outputSlot = slotDrawable(helper, SLOT_OUTPUT);
        this.extraSlot = slotDrawable(helper, SLOT_EXTRA);
        this.normalSlot = slotDrawable(helper, SLOT_NORMAL);
        this.powerSlot = slotDrawable(helper, SLOT_POWER);
        this.sourceIcon = new ItemStack(ItemsRegistry.SOURCE_GEM.asItem());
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

    @Override
    public void setRecipe(@NotNull IRecipeLayoutBuilder builder, @NotNull ImbuementJeiRecipe recipe, @NotNull IFocusGroup focuses) {
        builder.addInputSlot(INPUT_X, IO_Y)
                .setBackground(inputSlot, 0, 0)
                .addItemStacks(recipe.inputs());
        builder.addOutputSlot(OUTPUT_X, IO_Y)
                .setBackground(outputSlot, 0, 0)
                .addIngredient(VanillaTypes.ITEM_STACK, recipe.output());
        List<List<ItemStack>> pedestals = recipe.pedestals();
        for (int i = 0; i < Math.min(pedestals.size(), ImbuementJeiRecipe.MAX_PEDESTALS); i++) {
            List<ItemStack> stacks = pedestals.get(i);
            if (stacks.isEmpty()) {
                continue;
            }
            builder.addSlot(RecipeIngredientRole.CATALYST, PEDESTAL_X + i * PEDESTAL_STEP, PEDESTAL_Y)
                    .setBackground(normalSlot, 0, 0)
                    .addItemStacks(stacks);
        }
    }

    @Override
    public void draw(@NotNull ImbuementJeiRecipe recipe, @NotNull IRecipeSlotsView slots,
                     @NotNull GuiGraphics graphics, double mouseX, double mouseY) {
        // 两条竖条照 Mek 配方页的做法画成"满格"：深色边框 + 暗底 + 内侧填充，只表示这台机器吃魔源与电
        bar(graphics, BAR_X, BAR_Y, BAR_WIDTH, BAR_HEIGHT, SOURCE_COLOR);
        bar(graphics, ENERGY_BAR_X, BAR_Y, BAR_WIDTH, BAR_HEIGHT, ENERGY_COLOR);
        // 魔源槽：黄色（SlotType.EXTRA）+ 源宝石图标，纯装饰，消耗量走 tooltip
        extraSlot.draw(graphics, SOURCE_SLOT_X, SLOT_Y);
        graphics.renderItem(sourceIcon, SOURCE_SLOT_X + 1, SLOT_Y + 1);
        // 电力槽：绿框 + 深色闪电（SlotType.POWER + SlotOverlay.POWER 的配色），纯装饰
        powerSlot.draw(graphics, POWER_SLOT_X, SLOT_Y);
        drawBolt(graphics, POWER_SLOT_X, SLOT_Y, BOLT_COLOR);
        drawArrow(graphics);
    }

    /**
     * 竖向满格条：底纹直接用 Mek 自己的 bar 贴图（{@code GuiUtils.renderExtendedTexture} 的 9 宫格拉伸），
     * 与机器界面里 {@code GuiBar} 画出来的完全一样；内侧按 {@code GuiSourceBar} 的做法填 1px 缩进的色块。
     */
    private static void bar(GuiGraphics graphics, int x, int y, int width, int height, int fill) {
        GuiUtils.renderExtendedTexture(graphics, BAR_TEXTURE, 2, 2, x, y, width + 2, height + 2);
        graphics.fill(x + 1, y + 1, x + width + 1, y + height + 1, fill);
    }

    /** 电力槽里的闪电：深色三段落差，压在亮绿槽底上才看得清。 */
    private static void drawBolt(GuiGraphics graphics, int x, int y, int color) {
        graphics.fill(x + 9, y + 4, x + 12, y + 9, color);
        graphics.fill(x + 6, y + 9, x + 12, y + 12, color);
        graphics.fill(x + 8, y + 12, x + 11, y + 15, color);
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

    /** 悬停左侧魔源条时给出单次消耗。 */
    @Override
    public void getTooltip(@NotNull ITooltipBuilder tooltip, @NotNull ImbuementJeiRecipe recipe,
                           @NotNull IRecipeSlotsView slots, double mouseX, double mouseY) {
        if (recipe.source() > 0 && isOver(mouseX, mouseY, BAR_X - 2, BAR_Y, BAR_WIDTH + 4, BAR_HEIGHT)) {
            tooltip.add(Component.translatable("mekars.jei.source", recipe.source()));
        }
    }

    private static boolean isOver(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}