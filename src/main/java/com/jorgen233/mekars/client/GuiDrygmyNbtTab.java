package com.jorgen233.mekars.client;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.machine.drygmy.DrygmySimulatorTile;
import com.jorgen233.mekars.network.SetDrygmyNbtPayload;
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.GuiTexturedElement;
import mekanism.client.gui.tooltip.TooltipUtils;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 德格米模拟仓左侧栏的「战利品 NBT」开关页签。
 *
 * <p>完全照搬 Mek 电力页签（{@code GuiEnergyTab}）的做法：整个 26×26 页签**就是一张图**
 * （黑边 / 白高光 / 灰框 / 深色渐变底 / 绿色字，全部烘在贴图里），控件本身只负责
 * 「按状态挑图 + 点击切换 + 悬停 tooltip」，不画任何额外图形，也不做悬停提亮。</p>
 *
 * <p>位置：左侧栏 {@code x = -26}、{@code y = 111}，26×26——正好贴在电力页签（{@code y = 137}）上方，
 * 左侧栏自下而上是：电力页签 → 本开关。</p>
 *
 * <p>点击发 {@link SetDrygmyNbtPayload}，服务端改状态后经容器追踪器同步回来，图标随即在开/关之间切换。</p>
 */
public class GuiDrygmyNbtTab extends GuiTexturedElement {

    /** 关闭态：NBT 字样 + 半透明禁止叉（80%）。 */
    private static final ResourceLocation ICON_OFF =
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "gui/tabs/nbt_off.png");
    /** 开启态：NBT 字样。 */
    private static final ResourceLocation ICON_ON =
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "gui/tabs/nbt_on.png");

    /** 左侧栏 x：与 Mek 侧栏页签同位（26 宽完全伸出面板外）。 */
    private static final int TAB_X = -26;
    /** 左侧栏 y：电力页签在 137，26 高的页签正好贴在其上方。 */
    private static final int TAB_Y = 111;
    private static final int TAB_SIZE = 26;

    private final DrygmySimulatorTile tile;

    public GuiDrygmyNbtTab(IGuiWrapper gui, DrygmySimulatorTile tile) {
        super(ICON_OFF, gui, TAB_X, TAB_Y, TAB_SIZE, TAB_SIZE);
        this.tile = tile;
        updateTooltip(0, 0);
    }

    /** 当前状态决定用哪张图（与 Mek 电力页签按能量单位换图的做法一致）。 */
    @Override
    protected ResourceLocation getResource() {
        return tile.isLootNbtEnabled() ? ICON_ON : ICON_OFF;
    }

    @Override
    public void drawBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.drawBackground(guiGraphics, mouseX, mouseY, partialTicks);
        guiGraphics.blit(getResource(), relativeX, relativeY, 0.0F, 0.0F, width, height, width, height);
    }

    @Override
    public void onClick(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return;
        }
        PacketDistributor.sendToServer(new SetDrygmyNbtPayload(tile.getBlockPos(), !tile.isLootNbtEnabled()));
    }

    /** 悬停文案跟当前状态走：开着提示「生产 NBT 物品」，关着提示「不生产 NBT 物品」。 */
    @Override
    public void updateTooltip(int mouseX, int mouseY) {
        setTooltip(TooltipUtils.create(Component.translatable(tile.isLootNbtEnabled()
                ? "mekars.drygmy.tab.loot_nbt.on_hint"
                : "mekars.drygmy.tab.loot_nbt.off_hint")));
    }
}