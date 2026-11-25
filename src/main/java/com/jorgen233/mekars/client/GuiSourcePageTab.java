package com.jorgen233.mekars.client;

import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.GuiElement;
import mekanism.client.gui.element.GuiSideHolder;
import mekanism.client.gui.tooltip.TooltipUtils;
import mekanism.client.render.MekanismRenderer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * 侧配置二级窗口里的「魔源」页签：紫色页签底 + 魔源宝石图标。
 *
 * <p>结构照 Mek 的类型页签：外层 26×26 的 holder 底板（不响应点击）+ 内层 18×18 的按钮
 * （悬停高亮、点击命中）+ 按钮里的物品图标。<b>不新增贴图资源</b>：图标直接用 Ars 的
 * {@code ars_nouveau:source_gem} 物品渲染。</p>
 *
 * <p>坐标空间：窗口子元素绘制时坐标系已平移到面板左上角，所以绘制用 {@code relativeX} 系
 * （{@link #getButtonX()} 等），命中判定才用屏幕绝对坐标（{@code getX()}）。混用会让图标整体偏移一个面板。</p>
 */
public class GuiSourcePageTab extends GuiSideHolder {

    /** 页签图标：直接画 Ars 的魔源宝石物品，不复制美术资源。 */
    private static final Item SOURCE_GEM =
            BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("ars_nouveau", "source_gem"));
    private static final ItemStack SOURCE_GEM_STACK = new ItemStack(SOURCE_GEM);

    /** 页签本体 26×26、内层按钮 18×18，边框 = (26-18)/2。 */
    private static final int TAB_SIZE = 26;
    private static final int BUTTON_SIZE = 18;
    private static final int BORDER = (TAB_SIZE - BUTTON_SIZE) / 2;
    /** 物品图标 16×16，居中进 18×18 的按钮。 */
    private static final int ICON_SIZE = 16;
    private static final int ICON_OFFSET = (BUTTON_SIZE - ICON_SIZE) / 2;

    /** 页签着色：与「选择配方」页签同一个紫色。 */
    private static final int TAB_COLOR = 0xFF8A4FD0;

    private final GuiSourceSideConfigWindow<?> window;

    public GuiSourcePageTab(IGuiWrapper gui, GuiSourceSideConfigWindow<?> window, int x, int y) {
        super(gui, x, y, TAB_SIZE, true, false);
        this.window = window;
        this.active = true;
        this.clickSound = BUTTON_CLICK_SOUND;
        setTooltip(TooltipUtils.create(Component.translatable("mekars.gui.source_tab")));
    }

    @Override
    protected void colorTab(GuiGraphics guiGraphics) {
        MekanismRenderer.color(guiGraphics, TAB_COLOR);
    }

    /** 内层按钮的位置：与 Mek 的类型页签一样在底板里缩进一个边框。 */
    @Override
    protected int getButtonX() {
        return super.getButtonX() + BORDER + (left ? 1 : -1);
    }

    @Override
    protected int getButtonY() {
        return super.getButtonY() + BORDER;
    }

    @Override
    protected int getButtonWidth() {
        return BUTTON_SIZE;
    }

    @Override
    protected int getButtonHeight() {
        return BUTTON_SIZE;
    }

    /**
     * 绘制顺序与 Mek 的类型页签一致：holder 底板 → 内层按钮（悬停高亮）→ 按钮里的物品图标。
     *
     * <p>着色在 holder 画完时就已复位，所以宝石保持本色。</p>
     */
    @Override
    public void drawBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.drawBackground(guiGraphics, mouseX, mouseY, partialTicks);
        if (buttonBackground != GuiElement.ButtonBackground.NONE) {
            drawButton(guiGraphics, mouseX, mouseY);
        }
        gui().renderItem(guiGraphics, SOURCE_GEM_STACK, getButtonX() + ICON_OFFSET, getButtonY() + ICON_OFFSET);
    }

    /** 只有内层按钮响应点击：底板部分与 Mek 的页签一样不参与命中。 */
    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return active && visible
                && mouseX >= getX() + BORDER && mouseX < getRight() - BORDER
                && mouseY >= getY() + BORDER && mouseY < getBottom() - BORDER;
    }

    @Override
    public void onClick(double mouseX, double mouseY, int button) {
        window.selectSourcePage();
    }
}