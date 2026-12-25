package com.jorgen233.mekars.client.jei;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.client.recipeviewer.ImbuementRecipeLayout;
import com.jorgen233.mekars.client.recipeviewer.ImbuementRecipeSnapshot;
import com.jorgen233.mekars.client.recipeviewer.RecipeViewerDrawables;
import com.jorgen233.mekars.client.recipeviewer.RecipeViewerRender;
import com.jorgen233.mekars.machine.source.SourceItems;
import com.jorgen233.mekars.registry.ModBlocks;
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
public class ImbuementRecipeCategory implements IRecipeCategory<ImbuementRecipeSnapshot> {

    /** JEI 侧类别标识（只用于配方查看器，不进原版注册表）。 */
    public static final RecipeType<ImbuementRecipeSnapshot> TYPE = new RecipeType<>(
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "imbuement"), ImbuementRecipeSnapshot.class);

    private final IDrawable icon;
    private final IDrawable inputSlot;
    private final IDrawable outputSlot;
    private final IDrawable extraSlot;
    private final IDrawable normalSlot;

    public ImbuementRecipeCategory(IGuiHelper helper) {
        this.icon = helper.createDrawableItemStack(new ItemStack(ModBlocks.IMBUEMENT_MACHINE.get()));
        this.inputSlot = JeiDrawables.slot(helper, RecipeViewerDrawables.SLOT_INPUT);
        this.outputSlot = JeiDrawables.slot(helper, RecipeViewerDrawables.SLOT_OUTPUT);
        this.extraSlot = JeiDrawables.slot(helper, RecipeViewerDrawables.SLOT_EXTRA);
        this.normalSlot = JeiDrawables.slot(helper, RecipeViewerDrawables.SLOT_NORMAL);
    }

    @NotNull
    @Override
    public RecipeType<ImbuementRecipeSnapshot> getRecipeType() {
        return TYPE;
    }

    @NotNull
    @Override
    public Component getTitle() {
        return Component.translatable("mekars.jei.imbuement");
    }

    @Override
    public int getWidth() {
        return ImbuementRecipeLayout.WIDTH;
    }

    @Override
    public int getHeight() {
        return ImbuementRecipeLayout.HEIGHT;
    }

    @NotNull
    @Override
    public IDrawable getIcon() {
        return icon;
    }

    /** 配方原 id，JEI 用它保存收藏并在重建配方后反查。 */
    @NotNull
    @Override
    public ResourceLocation getRegistryName(@NotNull ImbuementRecipeSnapshot recipe) {
        return recipe.id();
    }

    @Override
    public void setRecipe(@NotNull IRecipeLayoutBuilder builder, @NotNull ImbuementRecipeSnapshot recipe,
                          @NotNull IFocusGroup focuses) {
        builder.addInputSlot(ImbuementRecipeLayout.INPUT_X, ImbuementRecipeLayout.IO_Y)
                .setBackground(inputSlot, RecipeViewerDrawables.SLOT_OFFSET, RecipeViewerDrawables.SLOT_OFFSET)
                .addItemStacks(recipe.inputs());
        builder.addOutputSlot(ImbuementRecipeLayout.OUTPUT_X, ImbuementRecipeLayout.IO_Y)
                .setBackground(outputSlot, RecipeViewerDrawables.SLOT_OFFSET, RecipeViewerDrawables.SLOT_OFFSET)
                .addIngredient(VanillaTypes.ITEM_STACK, recipe.output());
        // 魔源槽：把标签里所有能注入魔源的物品都塞进去，JEI 会自动轮询展示（与 Mek 的化学品输入槽一样）
        List<ItemStack> sourceItems = SourceItems.representatives();
        if (!sourceItems.isEmpty()) {
            builder.addSlot(RecipeIngredientRole.CATALYST, ImbuementRecipeLayout.SOURCE_SLOT_X,
                            ImbuementRecipeLayout.SLOT_Y)
                    .setBackground(extraSlot, RecipeViewerDrawables.SLOT_OFFSET, RecipeViewerDrawables.SLOT_OFFSET)
                    .addItemStacks(sourceItems);
        }
        List<List<ItemStack>> pedestals = recipe.pedestals();
        for (int i = 0; i < Math.min(pedestals.size(), ImbuementRecipeSnapshot.MAX_PEDESTALS); i++) {
            List<ItemStack> stacks = pedestals.get(i);
            if (stacks.isEmpty()) {
                continue;
            }
            builder.addSlot(RecipeIngredientRole.CATALYST,
                            ImbuementRecipeLayout.PEDESTAL_X + i * ImbuementRecipeLayout.PEDESTAL_STEP,
                            ImbuementRecipeLayout.PEDESTAL_Y)
                    .setBackground(normalSlot, RecipeViewerDrawables.SLOT_OFFSET, RecipeViewerDrawables.SLOT_OFFSET)
                    .addItemStacks(stacks)
                    .addRichTooltipCallback((view, tooltip) ->
                            tooltip.add(Component.translatable("mekars.jei.not_consumed")));
        }
    }

    @Override
    public void draw(@NotNull ImbuementRecipeSnapshot recipe, @NotNull IRecipeSlotsView slots,
                     @NotNull GuiGraphics graphics, double mouseX, double mouseY) {
        // 魔源条：Mek 的凹槽底纹 + 新生魔艺的魔源贴图平铺（动态流动，与发电机里的魔源表同一张）
        RecipeViewerRender.drawManaBar(graphics, ImbuementRecipeLayout.BAR_X, ImbuementRecipeLayout.BAR_Y,
                ImbuementRecipeLayout.BAR_WIDTH + 2, ImbuementRecipeLayout.BAR_HEIGHT + 2);
        // 能量条：同一张底纹 + Mek 自带的 FE 绿纹理
        RecipeViewerRender.drawEnergyBar(graphics, ImbuementRecipeLayout.ENERGY_BAR_X, ImbuementRecipeLayout.BAR_Y,
                ImbuementRecipeLayout.BAR_WIDTH + 2, ImbuementRecipeLayout.BAR_HEIGHT + 2);
        // 电力槽：绿框 + Mek 的闪电叠层（SlotType.POWER + SlotOverlay.POWER），纯装饰
        RecipeViewerRender.drawPowerSlot(graphics,
                ImbuementRecipeLayout.POWER_SLOT_X + RecipeViewerDrawables.SLOT_OFFSET,
                ImbuementRecipeLayout.SLOT_Y + RecipeViewerDrawables.SLOT_OFFSET);
        RecipeViewerDrawables.drawArrow(graphics, RecipeViewerDrawables.ARROW_RIGHT,
                ImbuementRecipeLayout.ARROW_X, ImbuementRecipeLayout.ARROW_Y,
                ImbuementRecipeLayout.ARROW_WIDTH, ImbuementRecipeLayout.ARROW_HEIGHT,
                RecipeViewerDrawables.cycleProgress());
    }

    /** 悬停左侧魔源条时给出单次消耗：默认显示缩写，按住 SHIFT 显示精确整数。 */
    @Override
    public void getTooltip(@NotNull ITooltipBuilder tooltip, @NotNull ImbuementRecipeSnapshot recipe,
                           @NotNull IRecipeSlotsView slots, double mouseX, double mouseY) {
        if (recipe.source() > 0
                && RecipeViewerDrawables.isOver(mouseX, mouseY,
                        ImbuementRecipeLayout.BAR_X - 2, ImbuementRecipeLayout.BAR_Y,
                        ImbuementRecipeLayout.BAR_WIDTH + 4, ImbuementRecipeLayout.BAR_HEIGHT)) {
            tooltip.add(Component.translatable("mekars.jei.source",
                    RecipeViewerDrawables.tooltipNumber(recipe.source())));
        }
    }
}
