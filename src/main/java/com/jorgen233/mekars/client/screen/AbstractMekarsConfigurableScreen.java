package com.jorgen233.mekars.client.screen;

import com.jorgen233.mekars.client.source.GuiSourceSideConfigTab;
import mekanism.client.gui.element.tab.window.GuiSideConfigurationTab;
import mekanism.client.gui.element.tab.window.GuiTransporterConfigTab;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.interfaces.ISideConfiguration;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;

/**
 * 带侧配置 / 物流页签的机器屏幕基类。
 *
 * <p>页签实例必须保存在字段里，交给 Mek 的窗口复活机制使用，否则关窗后页签会永久置灰。</p>
 */
public abstract class AbstractMekarsConfigurableScreen<TILE extends TileEntityMekanism & ISideConfiguration,
        CONTAINER extends MekanismTileContainer<TILE>> extends AbstractMekarsTileScreen<TILE, CONTAINER> {

    @Nullable
    private GuiSourceSideConfigTab<TILE> sideConfigTab;
    @Nullable
    private GuiTransporterConfigTab<TILE> transporterTab;

    protected AbstractMekarsConfigurableScreen(CONTAINER container, Inventory inventory, Component title) {
        super(container, inventory, title);
    }

    /** 挂上带「魔源」页的侧配置页签。 */
    protected void addSourceSideConfigTab() {
        this.sideConfigTab = addRenderableWidget(new GuiSourceSideConfigTab<>(this, tile, () -> this.sideConfigTab));
    }

    /** 挂上物流配置页签。 */
    protected void addTransporterConfigTab() {
        this.transporterTab = addRenderableWidget(
                new GuiTransporterConfigTab<>(this, tile, () -> this.transporterTab));
    }

    /** 按侧配置 → 物流的顺序挂上两个左侧栏页签。 */
    protected void addSourceConfigTabs() {
        addSourceSideConfigTab();
        addTransporterConfigTab();
    }
}
