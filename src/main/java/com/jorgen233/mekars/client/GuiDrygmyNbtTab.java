package com.jorgen233.mekars.client;

import com.jorgen233.mekars.machine.drygmy.DrygmySimulatorTile;
import com.jorgen233.mekars.network.SetDrygmyNbtPayload;
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.tab.GuiInsetToggleElement;
import mekanism.client.gui.tooltip.TooltipUtils;
import mekanism.client.render.MekanismRenderer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 德格米模拟仓右侧栏的「战利品 NBT」开关页签。
 *
 * <p>不自己画开关：直接用 Mek 的 {@link GuiInsetToggleElement}——它就是 Mek 能量页签
 * （{@code GuiEnergyTab}）开关用的那套「页签上叠一个可切换图标」的基类，两个图标 + 一个
 * {@code BooleanSupplier} 决定当前显示哪一个，点击回调由本类实现。</p>
 *
 * <p>点击发 {@link SetDrygmyNbtPayload} 给服务端，由服务端改状态后经容器追踪器同步回来；
 * 悬停文案跟着状态变（生产 / 不生产 NBT 物品）。</p>
 */
public class GuiDrygmyNbtTab extends GuiInsetToggleElement<DrygmySimulatorTile> {

    /** 两个 18×18 掩膜图标：关 = Mek 的灯灭，开 = 灯亮。 */
    private static final ResourceLocation ICON_OFF =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/tabs/energy_info_off.png");
    private static final ResourceLocation ICON_ON =
            ResourceLocation.fromNamespaceAndPath("mekanism", "gui/tabs/energy_info_on.png");

    /** 右侧栏 x：与 Mek 的右侧页签同位（面板宽 + 1）。 */
    private static final int TAB_X = DrygmySimulatorTile.PANEL_WIDTH + 1;
    /** 右侧栏 y：放在升级 / 安全 / 红石 / 能量 / 警告之下。 */
    private static final int TAB_Y = 146;
    private static final int TAB_WIDTH = 26;
    private static final int TAB_HEIGHT = 18;

    public GuiDrygmyNbtTab(IGuiWrapper gui, DrygmySimulatorTile tile) {
        super(gui, tile, TAB_X, TAB_Y, TAB_WIDTH, TAB_HEIGHT, false, ICON_OFF, ICON_ON, tile::isLootNbtEnabled);
        updateTooltip(0, 0);
    }

    @Override
    public void onClick(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return;
        }
        PacketDistributor.sendToServer(new SetDrygmyNbtPayload(dataSource.getBlockPos(), !dataSource.isLootNbtEnabled()));
    }

    /** 悬停文案跟当前状态走：开着提示「生产 NBT 物品」，关着提示「不生产 NBT 物品」。 */
    @Override
    public void updateTooltip(int mouseX, int mouseY) {
        setTooltip(TooltipUtils.create(Component.translatable(dataSource.isLootNbtEnabled()
                ? "mekars.drygmy.tab.loot_nbt.on_hint"
                : "mekars.drygmy.tab.loot_nbt.off_hint")));
    }

    /** 页签底色：开着偏绿、关着偏灰，图标另由基类按状态切换。 */
    @Override
    protected void colorTab(GuiGraphics guiGraphics) {
        MekanismRenderer.color(guiGraphics, dataSource.isLootNbtEnabled() ? 0xFF7ADF7A : 0xFF9A9A9A);
    }
}