package com.jorgen233.mekars.client;

import com.jorgen233.mekars.machine.source.SourceFaces;
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.GuiElement;
import mekanism.client.gui.element.tab.GuiConfigTypeTab;
import mekanism.client.gui.element.window.GuiSideConfiguration;
import mekanism.client.render.IFancyFontRenderer.TextAlignment;
import mekanism.common.inventory.container.SelectedWindowData;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.interfaces.ISideConfiguration;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * 带「魔源」页的侧配置窗口。
 *
 * <p>Mek 的页签种类写死在枚举里，无法给窗口追加一种新类型，所以这里沿用 Mek 的
 * {@code GuiSideConfiguration}，把「魔源」挂在 {@link SourceFaces#TYPE} 这个承载类型上：
 * 数据、存档、同步、点击包全部复用，外观只换页签图标/颜色与标题。</p>
 *
 * <p>Mek 自己的承载类型页签被永久隐藏（由 {@link GuiSourcePageTab} 顶替）；六个面按钮、
 * 自动弹出按钮、内屏与批量清空按钮都保持 Mek 原样。两种角色的差别只由服务端的 {@code ConfigInfo} 决定：</p>
 * <ul>
 *   <li>吃魔源的机器：只注册「接收」，{@code canEject(false)} → 弹出按钮照常显示但呈灰色，内屏显示「无法弹出」；</li>
 *   <li>产魔源的机器：只注册「输出」，{@code canEject(true)} → 弹出按钮可用，切换的就是该类型的
 *       {@code ejecting} 开关（随侧配置存档与同步），标题也换成「魔源输出配置」。</li>
 * </ul>
 */
public class GuiSourceSideConfigWindow<TILE extends TileEntityMekanism & ISideConfiguration> extends GuiSideConfiguration<TILE> {

    /** 页签边长：与 Mek 类型页签一致。 */
    private static final int TAB_HEIGHT = 26;
    /** 页签在窗口外缘的横向偏移（完全伸出面板外）。 */
    private static final int TAB_OFFSET = 26;
    /** 页签纵向步长与起始偏移，见 {@code GuiSideConfiguration} 的同类硬编码。 */
    private static final int TAB_STEP = 28;
    private static final int TAB_TOP = 2;
    /** 一列最多四个页签，超出后挂到窗口右侧。 */
    private static final int TAB_COLUMN_LIMIT = 4;

    @Nullable
    private GuiSourcePageTab sourceTab;
    /** 当前是否停在魔源页。 */
    private boolean sourceMode;
    /** 本机的魔源页是「输出」角色吗（决定标题文案）。 */
    private final boolean output;

    public GuiSourceSideConfigWindow(IGuiWrapper gui, int x, int y, TILE tile, SelectedWindowData windowData,
                                     boolean output) {
        super(gui, x, y, tile, windowData);
        this.output = output;
        // 父类构造末尾会调一次 updateTabs()（分派到本类重写），那时页签字段还是 null，重写里已做空判断
        int index = tile.getConfig().getTransmissions().indexOf(SourceFaces.TYPE);
        if (index >= 0) {
            int tabX = relativeX + (index < TAB_COLUMN_LIMIT ? -TAB_OFFSET : width);
            int tabY = relativeY + TAB_TOP + TAB_STEP * (index % TAB_COLUMN_LIMIT);
            sourceTab = addChild(new GuiSourcePageTab(gui, this, tabX, tabY));
        }
        refreshPageState();
    }

    /**
     * 切到魔源页。
     *
     * <p>刻意直接调 {@code super.updateTabs()}：本类的重写会把 {@code sourceMode} 复位成 false，
     * 而这里需要按魔源的 {@code ConfigInfo} 刷新六个面按钮与自动弹出按钮（后者因此变灰、内屏显示「无法弹出」）。</p>
     */
    void selectSourcePage() {
        sourceMode = true;
        setCurrentType(SourceFaces.TYPE);
        super.updateTabs();
        refreshPageState();
    }

    /** Mek 页签被点击时走到这里（父类构造末尾也会调一次），表示已经离开魔源页。 */
    @Override
    public void updateTabs() {
        sourceMode = false;
        super.updateTabs();
        refreshPageState();
    }

    /** 页签显隐：承载类型页签永久隐藏，本类页签只在非魔源页显示。 */
    private void refreshPageState() {
        if (sourceTab != null) {
            sourceTab.visible = !sourceMode;
            sourceTab.active = !sourceMode;
        }
        for (GuiElement child : children()) {
            if (child instanceof GuiConfigTypeTab tab && tab.getTransmissionType() == SourceFaces.TYPE) {
                tab.visible = false;
            }
        }
    }

    /**
     * 标题：魔源页不画 Mek 的「%s配置」标题，改画本页自己的标题。
     *
     * <p>父类这个方法只负责两行文字，所以跳过后不会丢别的绘制。</p>
     */
    @Override
    public void renderForeground(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (!sourceMode) {
            super.renderForeground(guiGraphics, mouseX, mouseY);
            return;
        }
        // 吃魔源的机器是「魔源配置」，产魔源的机器是「魔源输出配置」；两种角色共用本窗口
        drawTitleText(guiGraphics, Component.translatable(
                output ? "mekars.gui.source_sides_out" : "mekars.gui.source_sides"), 5);
        drawScrollingString(guiGraphics, Component.translatable(
                        output ? "mekars.gui.source_sides_sub_out" : "mekars.gui.source_sides_sub"), 0, 120,
                TextAlignment.CENTER, subheadingTextColor(), 4, false);
    }
}