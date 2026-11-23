package com.jorgen233.mekars.client;

import com.jorgen233.mekars.machine.source.SourceGeneratorTile;
import com.jorgen233.mekars.menu.SourceGeneratorContainer;
import mekanism.client.gui.GuiConfigurableTile;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * 魔源发电机的屏幕。
 *
 * <p>继承 {@link GuiConfigurableTile} 复用 Mek 的面板贴图、升级 / 红石 / 安全 / 侧配置页签与槽位绘制，
 * 因此本模组不新增 PNG、不手写面板。</p>
 *
 * <p>额外只加一个竖向能量条；发电机没有加工进度，不加进度箭头。</p>
 *
 * <p>TODO(C)：在 {@code drawForegroundText} 里补「魔源 X / Y」文本，需要 BE 先提供容器追踪器
 * （{@code SyncableInt}）把魔源值同步到客户端。</p>
 */
public class SourceGeneratorScreen extends GuiConfigurableTile<SourceGeneratorTile, SourceGeneratorContainer> {

    /** 能量条位置：Mek 机器面板右侧竖条的常规坐标。 */
    private static final int POWER_BAR_X = 158;
    private static final int POWER_BAR_Y = 26;

    public SourceGeneratorScreen(SourceGeneratorContainer container, Inventory inventory, Component title) {
        super(container, inventory, title);
    }

    @Override
    protected void addGuiElements() {
        // 页签（升级/红石/安全/侧配置）与面板由 Mek 基类加好
        super.addGuiElements();
        addRenderableWidget(new GuiVerticalPowerBar(this, tile.getEnergyContainer(), POWER_BAR_X, POWER_BAR_Y));
    }
}