package com.jorgen233.mekars.client.jei;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.client.SourceFormat;
import com.jorgen233.mekars.machine.source.SourceItems;
import com.jorgen233.mekars.registry.ModBlocks;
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
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 魔源附魔室的 JEI 配方页。
 *
 * <p>版面（见 {@code art/source-enchanting-jei/}）：中心沿用机器界面的 4 列 × 2 行基座 →
 * 中心格（输入2，中心物品 / 催化剂）→ 右向箭头 → 蓝格（产物）；左侧竖向魔源条（**只有配方需要魔源时才画**，
 * 数量靠悬停显示）与黄色魔源槽（同样只在配方消耗魔源时绘制，与灌注页左侧同位置，轮询展示可折算物品与源罐）、
 * 右侧贴着能量条正中的不可交互电力槽、右边缘竖向能量条；
 * 右下角写明这条配方的来源类别（附魔装置 / 附魔 / 魔法盔甲升级）。</p>
 *
 * <p>三种配方共用一个页签：普通装置配方、附魔书（左下写「附魔：锋利 III」，否则所有附魔书长得一样）、
 * 盔甲升级（左右是同一件盔甲的两个阶，左上写阶数；玩家查哪件就收窄到哪件）。</p>
 *
 * <p>基座与中心格一律用 {@link RecipeIngredientRole#INPUT}：它们在附魔室里是**消耗品**，而且 AE2 的样板编码
 * （{@code ae2jeiintegration} 的通用传输处理器）只读 {@code INPUT} / {@code OUTPUT} 两种角色，
 * 用 {@code CATALYST} 会让点「+」时样板输入为空。灌注页的基座保持 {@code CATALYST}：那台机器的基座不消耗，
 * 语义不同。</p>
 */
public class SourceEnchantingRecipeCategory implements IRecipeCategory<SourceEnchantingJeiRecipe> {

    /** JEI 侧类别标识（只用于配方查看器，不进原版注册表）。 */
    public static final RecipeType<SourceEnchantingJeiRecipe> TYPE = new RecipeType<>(
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "enchanting_room"),
            SourceEnchantingJeiRecipe.class);

    private static final int WIDTH = 176;
    private static final int HEIGHT = 88;
    private static final int SLOT_SIZE = 18;
    /** JEI 的槽坐标是「物品位置」，18×18 槽底要从 -1 开始画。 */
    private static final int SLOT_OFFSET = -1;

    /** 左侧竖向魔源条。 */
    private static final int BAR_X = 7;
    private static final int BAR_Y = 20;
    private static final int BAR_WIDTH = 4;
    private static final int BAR_HEIGHT = 52;
    /** 左侧魔源槽（与灌注页同坐标、同黄色额外槽底）。 */
    private static final int SOURCE_SLOT_X = 17;
    private static final int SOURCE_SLOT_Y = 35;
    /** 右边缘竖向能量条。 */
    private static final int ENERGY_BAR_X = 164;
    private static final int ENERGY_BAR_Y = 16;
    /** 不可交互的电力槽：贴能量条左侧、与能量条垂直居中、间隔 2px。 */
    private static final int POWER_SLOT_X = ENERGY_BAR_X - 2 - SLOT_SIZE;
    private static final int POWER_SLOT_Y = ENERGY_BAR_Y + (BAR_HEIGHT - SLOT_SIZE) / 2;

    /** 基座：4 列 × 2 行，与机器界面同一套坐标（面板内居中）。 */
    private static final int[] PEDESTAL_XS = {53, 71, 89, 107};
    private static final int[] PEDESTAL_YS = {16, 34};

    /** 中心格（输入2，中心物品 / 催化剂）。 */
    private static final int REAGENT_X = 48;
    private static final int REAGENT_Y = 56;
    /** 产物。 */
    private static final int OUTPUT_X = 112;
    private static final int OUTPUT_Y = 56;

    /** Mek 的进度箭头：{@code ProgressType.RIGHT}，32×8，三行（空 / 填充 / 警告填充）。 */
    private static final int ARROW_X = 72;
    private static final int ARROW_Y = 61;
    private static final int ARROW_WIDTH = 32;
    private static final int ARROW_HEIGHT = 8;
    private static final long ARROW_CYCLE_MS = 1000L;

    /** 右下角「来源」文本的基线。 */
    private static final int ORIGIN_Y = 78;
    private static final int TEXT_COLOR = 0x404040;
    /** 附魔说明用固定暗红，避免被附魔名自带的样式盖住。 */
    private static final int NOTE_COLOR = 0x961818;

    private static final ResourceLocation ARROW_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/progress/right.png");
    private static final ResourceLocation BAR_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/bar/base.png");
    private static final ResourceLocation ENERGY_FILL =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/bar/vertical_power.png");
    private static final ResourceLocation SLOT_INPUT =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/slot/input.png");
    private static final ResourceLocation SLOT_OUTPUT =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/slot/output.png");
    private static final ResourceLocation SLOT_INPUT_2 =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/slot/input_2.png");
    private static final ResourceLocation SLOT_EXTRA =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/slot/extra.png");
    private static final ResourceLocation SLOT_POWER =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/slot/power.png");
    private static final ResourceLocation SLOT_OVERLAY_POWER =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/slot/overlay_power.png");
    /** 新生魔艺的魔源贴图（与灌注页、发电机魔源表同一张）。 */
    private static final ResourceLocation MANA_STILL =
            ResourceLocation.fromNamespaceAndPath("ars_nouveau", "block/mana_still");

    private final IDrawable icon;
    private final IDrawable inputSlot;
    private final IDrawable outputSlot;
    private final IDrawable input2Slot;
    private final IDrawable extraSlot;
    private final IDrawable powerSlot;
    @Nullable
    private TextureAtlasSprite manaSprite;

    public SourceEnchantingRecipeCategory(IGuiHelper helper) {
        this.icon = helper.createDrawableItemStack(new ItemStack(ModBlocks.SOURCE_ENCHANTING_ROOM.get()));
        this.inputSlot = slotDrawable(helper, SLOT_INPUT);
        this.outputSlot = slotDrawable(helper, SLOT_OUTPUT);
        this.input2Slot = slotDrawable(helper, SLOT_INPUT_2);
        this.extraSlot = slotDrawable(helper, SLOT_EXTRA);
        this.powerSlot = slotDrawable(helper, SLOT_POWER);
    }

    /** 取一张 18×18 的 Mek 槽贴图（必须显式声明贴图尺寸，否则 JEI 按 256×256 算 UV）。 */
    private static IDrawable slotDrawable(IGuiHelper helper, ResourceLocation texture) {
        return helper.drawableBuilder(texture, 0, 0, SLOT_SIZE, SLOT_SIZE)
                .setTextureSize(SLOT_SIZE, SLOT_SIZE)
                .build();
    }

    @NotNull
    @Override
    public RecipeType<SourceEnchantingJeiRecipe> getRecipeType() {
        return TYPE;
    }

    @NotNull
    @Override
    public Component getTitle() {
        return Component.translatable("mekars.jei.enchanting_room");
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
    public ResourceLocation getRegistryName(@NotNull SourceEnchantingJeiRecipe recipe) {
        return recipe.id();
    }

    @Override
    public void setRecipe(@NotNull IRecipeLayoutBuilder builder, @NotNull SourceEnchantingJeiRecipe recipe,
                          @NotNull IFocusGroup focuses) {
        // 魔源槽：与灌注页左侧一致，把标签里所有能注入魔源的物品都塞进去，JEI 自动轮询展示；
        // 配方不消耗魔源时不绘制该槽
        if (recipe.sourceCost() > 0) {
            List<ItemStack> sourceItems = SourceItems.representatives();
            if (!sourceItems.isEmpty()) {
                builder.addSlot(RecipeIngredientRole.CATALYST, SOURCE_SLOT_X, SOURCE_SLOT_Y)
                        .setBackground(extraSlot, SLOT_OFFSET, SLOT_OFFSET)
                        .addItemStacks(sourceItems);
            }
        }
        // 基座：固定画满 8 个槽位（没配方的位置也留空槽底，和机器界面一致），物品无序。
        // 角色用 INPUT：基座物品会被机器消耗，也是 AE2 样板编码唯一认的输入角色
        List<List<ItemStack>> pedestals = recipe.pedestals();
        for (int i = 0; i < SourceEnchantingJeiRecipe.MAX_PEDESTALS; i++) {
            var slot = builder.addSlot(RecipeIngredientRole.INPUT,
                            PEDESTAL_XS[i % PEDESTAL_XS.length], PEDESTAL_YS[i / PEDESTAL_XS.length])
                    .setBackground(inputSlot, SLOT_OFFSET, SLOT_OFFSET);
            if (i < pedestals.size() && !pedestals.get(i).isEmpty()) {
                slot.addItemStacks(pedestals.get(i));
            }
        }
        // 中心格（输入2）：普通配方是中心物品，附魔书是书，盔甲升级是「低一阶的那件盔甲」
        List<ItemStack> reagent = recipe.reagent();
        List<ItemStack> outputs = recipe.outputs();
        int focused = focusedIndex(recipe, focuses);
        if (focused >= 0) {
            // 盔甲升级：左右两列同序配对，收窄到玩家正在查的那一件，做到「左边什么样右边就什么样」
            reagent = List.of(recipe.reagent().get(focused));
            outputs = List.of(recipe.outputs().get(focused));
        }
        if (!reagent.isEmpty()) {
            // 中心格同样是消耗品：用 INPUT，AE2 样板编码才会把它一起编进样板
            builder.addSlot(RecipeIngredientRole.INPUT, REAGENT_X, REAGENT_Y)
                    .setBackground(input2Slot, SLOT_OFFSET, SLOT_OFFSET)
                    .addItemStacks(reagent);
        }
        if (!outputs.isEmpty()) {
            builder.addOutputSlot(OUTPUT_X, OUTPUT_Y)
                    .setBackground(outputSlot, SLOT_OFFSET, SLOT_OFFSET)
                    .addItemStacks(outputs);
        }
    }

    /**
     * 找出玩家正在查的那件盔甲在「同序配对」里的下标。
     *
     * <p>只看物品本身、不看组件：玩家手里的盔甲带着自己的阶数与染色，页面上的那一栈是配方要求的那一阶，
     * 两边组件必然不同，按组件比会永远对不上。</p>
     *
     * @return 配对下标；不是配对页（或焦点不在候选里）时返回 -1，表示陈列全部候选
     */
    private static int focusedIndex(SourceEnchantingJeiRecipe recipe, IFocusGroup focuses) {
        if (focuses.isEmpty() || recipe.outputs().size() <= 1
                || recipe.reagent().size() != recipe.outputs().size()) {
            return -1;
        }
        List<Item> focusedItems = new ArrayList<>();
        focuses.getItemStackFocuses().forEach(focus -> focusedItems.add(focus.getTypedValue().getIngredient().getItem()));
        if (focusedItems.isEmpty()) {
            return -1;
        }
        for (int i = 0; i < recipe.reagent().size(); i++) {
            if (focusedItems.contains(recipe.reagent().get(i).getItem())) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public void draw(@NotNull SourceEnchantingJeiRecipe recipe, @NotNull IRecipeSlotsView slots,
                     @NotNull GuiGraphics graphics, double mouseX, double mouseY) {
        // 魔源条：只有配方需要魔源时才画
        if (recipe.sourceCost() > 0) {
            GuiUtils.renderExtendedTexture(graphics, BAR_TEXTURE, 2, 2, BAR_X, BAR_Y, BAR_WIDTH + 2, BAR_HEIGHT + 2);
            drawMana(graphics, BAR_X + 1, BAR_Y + 1);
        }
        // 能量条 + 不可交互的电力槽
        GuiUtils.renderExtendedTexture(graphics, BAR_TEXTURE, 2, 2, ENERGY_BAR_X, ENERGY_BAR_Y,
                BAR_WIDTH + 2, BAR_HEIGHT + 2);
        graphics.blit(ENERGY_FILL, ENERGY_BAR_X + 1, ENERGY_BAR_Y + 1, 0, 0,
                BAR_WIDTH, BAR_HEIGHT, BAR_WIDTH, BAR_HEIGHT);
        powerSlot.draw(graphics, POWER_SLOT_X + SLOT_OFFSET, POWER_SLOT_Y + SLOT_OFFSET);
        graphics.blit(SLOT_OVERLAY_POWER, POWER_SLOT_X + SLOT_OFFSET, POWER_SLOT_Y + SLOT_OFFSET, 0, 0,
                SLOT_SIZE, SLOT_SIZE, SLOT_SIZE, SLOT_SIZE);
        drawArrow(graphics);
        // 文本：右下「来源」（按配方所属类别）、左上说明（附魔名 / 盔甲阶数）。末尾 false = 关阴影：
        // 5 参的 drawString 默认带投影，原版像素字体压在浅色 JEI 背景上会糊成一团
        var font = Minecraft.getInstance().font;
        Component origin = Component.translatable("mekars.jei.enchanting.origin", recipe.origin().title());
        graphics.drawString(font, origin, WIDTH - 6 - font.width(origin), ORIGIN_Y, TEXT_COLOR, false);
        if (recipe.note() != null) {
            // 固定暗红：附魔名可能被其他模组改写样式，说明文案都按纯文本统一着色
            graphics.drawString(font, recipe.note(), 3, 3, NOTE_COLOR, false);
        }
    }

    /** 把魔源贴图平铺进条的内部；{@code drawTiledSprite} 从 y 起点向上铺，所以起点给底边。 */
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

    /** 悬停左侧魔源条时给出一条配方的魔源消耗：默认显示缩写，按住 SHIFT 显示精确整数。 */
    @Override
    public void getTooltip(@NotNull ITooltipBuilder tooltip, @NotNull SourceEnchantingJeiRecipe recipe,
                           @NotNull IRecipeSlotsView slots, double mouseX, double mouseY) {
        if (recipe.sourceCost() > 0 && isOver(mouseX, mouseY, BAR_X - 2, BAR_Y, BAR_WIDTH + 4, BAR_HEIGHT)) {
            String cost = Screen.hasShiftDown()
                    ? Integer.toString(recipe.sourceCost())
                    : SourceFormat.of(recipe.sourceCost());
            tooltip.add(Component.translatable("mekars.jei.enchanting.source", cost));
        }
    }

    private static boolean isOver(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
