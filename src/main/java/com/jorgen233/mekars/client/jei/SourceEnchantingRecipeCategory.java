package com.jorgen233.mekars.client.jei;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.client.recipeviewer.RecipeViewerDrawables;
import com.jorgen233.mekars.client.recipeviewer.RecipeViewerRender;
import com.jorgen233.mekars.client.recipeviewer.SourceEnchantingRecipeLayout;
import com.jorgen233.mekars.client.recipeviewer.SourceEnchantingRecipeSnapshot;
import com.jorgen233.mekars.machine.source.SourceItems;
import com.jorgen233.mekars.registry.ModBlocks;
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
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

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
public class SourceEnchantingRecipeCategory implements IRecipeCategory<SourceEnchantingRecipeSnapshot> {

    /** JEI 侧类别标识（只用于配方查看器，不进原版注册表）。 */
    public static final RecipeType<SourceEnchantingRecipeSnapshot> TYPE = new RecipeType<>(
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "enchanting_room"),
            SourceEnchantingRecipeSnapshot.class);

    private final IDrawable icon;
    private final IDrawable inputSlot;
    private final IDrawable outputSlot;
    private final IDrawable input2Slot;
    private final IDrawable extraSlot;

    public SourceEnchantingRecipeCategory(IGuiHelper helper) {
        this.icon = helper.createDrawableItemStack(new ItemStack(ModBlocks.SOURCE_ENCHANTING_ROOM.get()));
        this.inputSlot = JeiDrawables.slot(helper, RecipeViewerDrawables.SLOT_INPUT);
        this.outputSlot = JeiDrawables.slot(helper, RecipeViewerDrawables.SLOT_OUTPUT);
        this.input2Slot = JeiDrawables.slot(helper, RecipeViewerDrawables.SLOT_INPUT_2);
        this.extraSlot = JeiDrawables.slot(helper, RecipeViewerDrawables.SLOT_EXTRA);
    }

    @NotNull
    @Override
    public RecipeType<SourceEnchantingRecipeSnapshot> getRecipeType() {
        return TYPE;
    }

    @NotNull
    @Override
    public Component getTitle() {
        return Component.translatable("mekars.jei.enchanting_room");
    }

    @Override
    public int getWidth() {
        return SourceEnchantingRecipeLayout.WIDTH;
    }

    @Override
    public int getHeight() {
        return SourceEnchantingRecipeLayout.HEIGHT;
    }

    @NotNull
    @Override
    public IDrawable getIcon() {
        return icon;
    }

    /** 配方原 id，JEI 用它保存收藏并在重建配方后反查。 */
    @NotNull
    @Override
    public ResourceLocation getRegistryName(@NotNull SourceEnchantingRecipeSnapshot recipe) {
        return recipe.id();
    }

    @Override
    public void setRecipe(@NotNull IRecipeLayoutBuilder builder, @NotNull SourceEnchantingRecipeSnapshot recipe,
                          @NotNull IFocusGroup focuses) {
        // 魔源槽：与灌注页左侧一致，把标签里所有能注入魔源的物品都塞进去，JEI 自动轮询展示；
        // 配方不消耗魔源时不绘制该槽
        if (recipe.sourceCost() > 0) {
            List<ItemStack> sourceItems = SourceItems.representatives();
            if (!sourceItems.isEmpty()) {
                builder.addSlot(RecipeIngredientRole.CATALYST, SourceEnchantingRecipeLayout.SOURCE_SLOT_X,
                                SourceEnchantingRecipeLayout.SOURCE_SLOT_Y)
                        .setBackground(extraSlot, RecipeViewerDrawables.SLOT_OFFSET, RecipeViewerDrawables.SLOT_OFFSET)
                        .addItemStacks(sourceItems);
            }
        }
        // 基座：固定画满 8 个槽位（没配方的位置也留空槽底，和机器界面一致），物品无序。
        // 角色用 INPUT：基座物品会被机器消耗，也是 AE2 样板编码唯一认的输入角色
        List<List<ItemStack>> pedestals = recipe.pedestals();
        for (int i = 0; i < SourceEnchantingRecipeSnapshot.MAX_PEDESTALS; i++) {
            var slot = builder.addSlot(RecipeIngredientRole.INPUT,
                            SourceEnchantingRecipeLayout.PEDESTAL_XS[i % SourceEnchantingRecipeLayout.PEDESTAL_XS.length],
                            SourceEnchantingRecipeLayout.PEDESTAL_YS[i / SourceEnchantingRecipeLayout.PEDESTAL_XS.length])
                    .setBackground(inputSlot, RecipeViewerDrawables.SLOT_OFFSET, RecipeViewerDrawables.SLOT_OFFSET);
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
            builder.addSlot(RecipeIngredientRole.INPUT, SourceEnchantingRecipeLayout.REAGENT_X,
                            SourceEnchantingRecipeLayout.REAGENT_Y)
                    .setBackground(input2Slot, RecipeViewerDrawables.SLOT_OFFSET, RecipeViewerDrawables.SLOT_OFFSET)
                    .addItemStacks(reagent);
        }
        if (!outputs.isEmpty()) {
            builder.addOutputSlot(SourceEnchantingRecipeLayout.OUTPUT_X, SourceEnchantingRecipeLayout.OUTPUT_Y)
                    .setBackground(outputSlot, RecipeViewerDrawables.SLOT_OFFSET, RecipeViewerDrawables.SLOT_OFFSET)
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
    private static int focusedIndex(SourceEnchantingRecipeSnapshot recipe, IFocusGroup focuses) {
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
    public void draw(@NotNull SourceEnchantingRecipeSnapshot recipe, @NotNull IRecipeSlotsView slots,
                     @NotNull GuiGraphics graphics, double mouseX, double mouseY) {
        // 魔源条：只有配方需要魔源时才画
        if (recipe.sourceCost() > 0) {
            RecipeViewerRender.drawManaBar(graphics, SourceEnchantingRecipeLayout.BAR_X,
                    SourceEnchantingRecipeLayout.BAR_Y,
                    SourceEnchantingRecipeLayout.BAR_WIDTH + 2, SourceEnchantingRecipeLayout.BAR_HEIGHT + 2);
        }
        // 能量条 + 不可交互的电力槽
        RecipeViewerRender.drawEnergyBar(graphics, SourceEnchantingRecipeLayout.ENERGY_BAR_X,
                SourceEnchantingRecipeLayout.ENERGY_BAR_Y,
                SourceEnchantingRecipeLayout.BAR_WIDTH + 2, SourceEnchantingRecipeLayout.BAR_HEIGHT + 2);
        RecipeViewerRender.drawPowerSlot(graphics,
                SourceEnchantingRecipeLayout.POWER_SLOT_X + RecipeViewerDrawables.SLOT_OFFSET,
                SourceEnchantingRecipeLayout.POWER_SLOT_Y + RecipeViewerDrawables.SLOT_OFFSET);
        RecipeViewerDrawables.drawArrow(graphics, RecipeViewerDrawables.ARROW_RIGHT,
                SourceEnchantingRecipeLayout.ARROW_X, SourceEnchantingRecipeLayout.ARROW_Y,
                SourceEnchantingRecipeLayout.ARROW_WIDTH, SourceEnchantingRecipeLayout.ARROW_HEIGHT,
                RecipeViewerDrawables.cycleProgress());
        // 文本：右下「来源」（按配方所属类别）、左上说明（附魔名 / 盔甲阶数）。末尾 false = 关阴影：
        // 5 参的 drawString 默认带投影，原版像素字体压在浅色 JEI 背景上会糊成一团
        var font = Minecraft.getInstance().font;
        Component origin = Component.translatable("mekars.jei.origin", recipe.origin().title());
        graphics.drawString(font, origin, SourceEnchantingRecipeLayout.WIDTH - 6 - font.width(origin),
                SourceEnchantingRecipeLayout.ORIGIN_Y, SourceEnchantingRecipeLayout.TEXT_COLOR, false);
        if (recipe.note() != null) {
            // 固定暗红：附魔名可能被其他模组改写样式，说明文案都按纯文本统一着色
            graphics.drawString(font, recipe.note(), 3, 3, SourceEnchantingRecipeLayout.NOTE_COLOR, false);
        }
    }

    /** 悬停左侧魔源条时给出一条配方的魔源消耗：默认显示缩写，按住 SHIFT 显示精确整数。 */
    @Override
    public void getTooltip(@NotNull ITooltipBuilder tooltip, @NotNull SourceEnchantingRecipeSnapshot recipe,
                           @NotNull IRecipeSlotsView slots, double mouseX, double mouseY) {
        if (recipe.sourceCost() > 0
                && RecipeViewerDrawables.isOver(mouseX, mouseY,
                        SourceEnchantingRecipeLayout.BAR_X - 2, SourceEnchantingRecipeLayout.BAR_Y,
                        SourceEnchantingRecipeLayout.BAR_WIDTH + 4, SourceEnchantingRecipeLayout.BAR_HEIGHT)) {
            tooltip.add(Component.translatable("mekars.jei.enchanting.source",
                    RecipeViewerDrawables.tooltipNumber(recipe.sourceCost())));
        }
    }
}
