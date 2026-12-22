package com.jorgen233.mekars.client;

import com.jorgen233.mekars.network.SyncImbuementRecipesPayload;
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.GuiElement;
import mekanism.client.recipe_viewer.interfaces.IRecipeViewerIngredientHelper;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * 配方网格里的一格：Mek 槽底贴图 + 产物图标，可悬停、可点击。
 *
 * <p>做成 {@link GuiElement} 的子元素（挂在悬浮窗下），坐标与绘制都走 Mek 的「相对面板坐标」约定：
 * 构造参数是相对坐标，绘制用 {@code relativeX / relativeY}。</p>
 *
 * <p>刻意不继承 Mek 的 {@code GuiSlot}：后者实现了配方查看器（JEI/REI/EMI）的幽灵目标接口，
 * 会把悬停与点击交给查看器，表现成"点配方图标跳到手册"。本类只实现
 * {@link IRecipeViewerIngredientHelper}，把鼠标所在格子的产物交给 Mek 的通用配方查看器处理器
 * （查询/收藏走普通物品路径，点击仍由本类处理），不注册幽灵目标或可点击区域。</p>
 *
 * <p>当前页面对应的配方由窗口按帧供给：{@code entrySupplier} 返回 null 时本格不绘制、也不接受点击，
 * 因此配方代际对不上（例如 {@code /reload} 后列表还没到）不会出现错位图标。</p>
 */
final class GuiRecipeCell extends GuiElement implements IRecipeViewerIngredientHelper {

    /** 格子边长（物品 16×16 居中，四周各留 1px）。 */
    static final int SIZE = 18;
    /** Mek 自己的槽底贴图（18×18），与容器里的真实槽位同一张。 */
    private static final ResourceLocation SLOT_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/slot/normal.png");

    /** 悬停时的白色提亮（与 Mek 槽位悬停色一致）。 */
    private static final int HOVER_TINT = 0x80FFFFFF;
    /** 选中格的亮蓝底与描边（描边与底同色系，比白色更贴合蓝底高亮）。 */
    private static final int SELECTED_TINT = 0x602F6FB5;
    private static final int SELECTED_BORDER = 0xFF3F9BFF;

    private final Supplier<SyncImbuementRecipesPayload.RecipeEntry> entrySupplier;
    private final BooleanSupplier selected;
    private final IClickable onPress;

    GuiRecipeCell(IGuiWrapper gui, int x, int y,
                  Supplier<SyncImbuementRecipesPayload.RecipeEntry> entrySupplier,
                  BooleanSupplier selected, IClickable onPress) {
        super(gui, x, y, SIZE, SIZE);
        this.entrySupplier = entrySupplier;
        this.selected = selected;
        this.onPress = onPress;
        this.clickSound = BUTTON_CLICK_SOUND;
    }

    @Nullable
    private SyncImbuementRecipesPayload.RecipeEntry entry() {
        return entrySupplier.get();
    }

    @Override
    public void renderWidget(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        SyncImbuementRecipesPayload.RecipeEntry entry = entry();
        if (entry == null || entry.output().isEmpty()) {
            return;
        }
        guiGraphics.blit(SLOT_TEXTURE, relativeX, relativeY, 0.0F, 0.0F, SIZE, SIZE, SIZE, SIZE);
        int innerLeft = relativeX + 1;
        int innerTop = relativeY + 1;
        int innerRight = relativeX + SIZE - 1;
        int innerBottom = relativeY + SIZE - 1;
        if (selected.getAsBoolean()) {
            // 白边画在内圈，避免与相邻格子的边框重叠
            guiGraphics.fill(innerLeft, innerTop, innerRight, innerBottom, SELECTED_TINT);
            guiGraphics.fill(innerLeft, innerTop, innerRight, innerTop + 1, SELECTED_BORDER);
            guiGraphics.fill(innerLeft, innerBottom - 1, innerRight, innerBottom, SELECTED_BORDER);
            guiGraphics.fill(innerLeft, innerTop, innerLeft + 1, innerBottom, SELECTED_BORDER);
            guiGraphics.fill(innerRight - 1, innerTop, innerRight, innerBottom, SELECTED_BORDER);
        }
        if (isMouseOverCheckWindows(mouseX, mouseY)) {
            guiGraphics.fill(innerLeft, innerTop, innerRight, innerBottom, HOVER_TINT);
        }
        gui().renderItem(guiGraphics, entry.output(), innerLeft, innerTop);
        // 右下角 1/4 画主输入：同一个产物可能对应多条配方（例如青金石 / 紫水晶 → 源宝石），
        // 只看产物图标分不出来，缩略的主输入才是区分点
        ItemStack input = entry.inputGhost();
        if (!input.isEmpty()) {
            RecipeInputBadge.render(gui(), guiGraphics, input, relativeX, relativeY);
        }
    }

    /**
     * 配方查看器查询/收藏用：整格始终返回产物，不区分右下角的主输入缩略图。
     *
     * <p>空配方格不提供物品。</p>
     */
    @Override
    public Optional<?> getIngredient(double mouseX, double mouseY) {
        SyncImbuementRecipesPayload.RecipeEntry entry = entry();
        if (entry == null || entry.output().isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(entry.output());
    }

    /** 产物图标的屏幕命中矩形（整格共享，不随鼠标是否在缩略图上变化）。 */
    @Override
    public Rect2i getIngredientBounds(double mouseX, double mouseY) {
        return new Rect2i(getX() + 1, getY() + 1, 16, 16);
    }

    /** 只有确实存在配方的格子才吃掉点击。 */
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0 || entry() == null || !isMouseOver(mouseX, mouseY)) {
            return false;
        }
        playDownSound(minecraft.getSoundManager());
        return onPress.onClick(this, mouseX, mouseY);
    }

    /**
     * 悬停提示：产物 + 主输入 + 基座 + 魔源。
     *
     * <p>光看图标仍可能分不清同类配方，所以把原材料写全；Mek 在屏幕的最上层批次里调用本方法，
     * 该批次已把坐标原点移回屏幕左上角，所以这里可以直接用绝对鼠标坐标绘制。</p>
     */
    @Override
    public void renderToolTip(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY) {
        SyncImbuementRecipesPayload.RecipeEntry entry = entry();
        if (entry == null || entry.output().isEmpty()) {
            return;
        }
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("mekars.gui.recipe_output", entry.output().getHoverName()));
        if (!entry.inputGhost().isEmpty()) {
            lines.add(Component.translatable("mekars.gui.recipe_input", entry.inputGhost().getHoverName()));
        }
        if (!entry.pedestalGhosts().isEmpty()) {
            lines.add(Component.translatable("mekars.gui.recipe_pedestals", joinNames(entry.pedestalGhosts())));
        }
        lines.add(Component.translatable("mekars.gui.recipe_source", entry.source()));
        guiGraphics.renderTooltip(font(), lines, entry.output().getTooltipImage(), entry.output(), mouseX, mouseY);
    }

    /** 把若干物品名拼成一行（分隔符走语言文件，中英文用各自的标点）。 */
    private static Component joinNames(List<ItemStack> stacks) {
        MutableComponent joined = Component.empty();
        for (int i = 0; i < stacks.size(); i++) {
            if (i > 0) {
                joined.append(Component.translatable("mekars.gui.list_separator"));
            }
            joined.append(stacks.get(i).getHoverName());
        }
        return joined;
    }
}