package com.jorgen233.mekars.client;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.machine.debug.DebugMachineTile;
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.tab.window.GuiWindowCreatorTab;
import mekanism.client.gui.element.window.GuiWindow;
import mekanism.client.gui.tooltip.TooltipUtils;
import mekanism.client.render.MekanismRenderer;
import mekanism.common.inventory.container.SelectedWindowData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

/**
 * 调试机器侧栏的「测试」页签。
 *
 * <p>走 Mek 的 {@link GuiWindowCreatorTab}：点击 = 新建一个窗口压进窗口栈、把自己置灰；
 * 窗口关闭时由 {@link GuiWindowCreatorTab} 通过 {@code elementSupplier} 把页签复活。
 * 因此屏幕必须把页签存进字段，{@code elementSupplier} 直接返回该字段，不能每次新建实例。</p>
 *
 * <p>几何值全部写死：左侧栏固定 {@code x = -26}（完全伸出面板外），y=62 是本机左侧栏的空位
 * （侧配置 6、物流 34、警告 109 已被占用）。图标为 18×18 单色掩膜，颜色由 {@link #colorTab} 决定。</p>
 */
public class GuiDebugTab extends GuiWindowCreatorTab<DebugMachineTile, GuiDebugTab> {

    /** 页签图标：18×18 单色掩膜（{@code assets/mekars/gui/tabs/debug.png}）。 */
    private static final ResourceLocation ICON =
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "gui/tabs/debug.png");

    /** 页签着色：与界面的魔源条同一个紫色。 */
    private static final int TAB_COLOR = 0xFF8A4FD0;

    /** 左侧栏 x：26 宽完全伸出面板外。 */
    private static final int TAB_X = -26;
    /** 左侧栏空位 y（侧配置 6 / 物流 34 / 警告 109 之外）。 */
    private static final int TAB_Y = 62;
    /** 侧栏本体尺寸：宽固定 26，高 18 是单行动页签的标准值。 */
    private static final int TAB_WIDTH = 26;
    private static final int TAB_HEIGHT = 18;
    /** 图标边长（内嵌 18×18，边框由基类按 (26-18)/2 算出）。 */
    private static final int ICON_SIZE = 18;

    public GuiDebugTab(IGuiWrapper gui, DebugMachineTile tile, Supplier<GuiDebugTab> elementSupplier) {
        super(ICON, gui, tile, TAB_X, TAB_Y, TAB_WIDTH, TAB_HEIGHT, true, elementSupplier);
        setTooltip(TooltipUtils.create(Component.translatable("mekars.gui.test_tab")));
    }

    @Override
    protected void colorTab(GuiGraphics guiGraphics) {
        MekanismRenderer.color(guiGraphics, TAB_COLOR);
    }

    @Override
    protected GuiWindow createWindow(SelectedWindowData windowData) {
        return GuiDebugWindow.open(gui(), windowData);
    }

    @Override
    protected SelectedWindowData getNextWindowData() {
        // 调试窗口不记忆位置、不可图钉：UNSPECIFIED 的 saveName 为 null，Mek 会跳过配置读写
        return SelectedWindowData.UNSPECIFIED;
    }
}