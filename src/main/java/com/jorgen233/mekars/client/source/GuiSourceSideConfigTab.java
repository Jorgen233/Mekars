package com.jorgen233.mekars.client.source;

import java.util.function.Supplier;
import com.jorgen233.mekars.machine.source.SourceFaces;
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.tab.window.GuiSideConfigurationTab;
import mekanism.client.gui.element.window.GuiWindow;
import mekanism.common.inventory.container.SelectedWindowData;
import mekanism.common.inventory.container.SelectedWindowData.WindowType;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.interfaces.ISideConfiguration;

/**
 * 侧栏的侧配置页签：外观与 Mek 的齿轮页签完全一致，只是点开的是带「魔源」页的窗口。
 *
 * <p>屏幕必须把这个页签存进字段，并用 {@code () -> this.字段} 作 {@code elementSupplier}，
 * 否则关窗后复活的是另一个实例，屏幕上那个页签会永久置灰。</p>
 *
 * <p>窗口类型沿用 {@link WindowType#SIDE_CONFIG}：位置记忆与图钉行为都与 Mek 侧配置窗口相同。</p>
 */
public class GuiSourceSideConfigTab<TILE extends TileEntityMekanism & ISideConfiguration>
        extends GuiSideConfigurationTab<TILE> {

    /** 侧配置窗口尺寸与初始位置（与 Mek 一致）。 */
    private static final int WINDOW_WIDTH = 156;
    private static final int WINDOW_TOP = 15;

    private static final SelectedWindowData WINDOW_DATA = new SelectedWindowData(WindowType.SIDE_CONFIG);

    public GuiSourceSideConfigTab(IGuiWrapper gui, TILE tile, Supplier<GuiSideConfigurationTab<TILE>> elementSupplier) {
        super(gui, tile, elementSupplier);
    }

    @Override
    protected GuiWindow createWindow(SelectedWindowData windowData) {
        // 角色（吃魔源 / 产魔源）由数据源的侧配置决定：窗口标题跟着变，其它行为一致
        return new GuiSourceSideConfigWindow<>(gui(), (getGuiWidth() - WINDOW_WIDTH) / 2, WINDOW_TOP, dataSource,
                windowData, SourceFaces.isOutputTile(dataSource));
    }

    @Override
    protected SelectedWindowData getNextWindowData() {
        return WINDOW_DATA;
    }
}