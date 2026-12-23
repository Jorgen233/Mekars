package com.jorgen233.mekars.client.screen.drygmy;

import com.jorgen233.mekars.client.gui.AbstractToggleTexturedTab;
import com.jorgen233.mekars.machine.drygmy.IDrygmyLootNbt;
import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.network.SetDrygmyNbtPayload;
import mekanism.client.gui.IGuiWrapper;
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
public class GuiDrygmyNbtTab extends AbstractToggleTexturedTab {

    /** 关闭态：NBT 字样 + 半透明禁止叉（80%）。 */
    private static final ResourceLocation ICON_OFF =
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "gui/tabs/nbt_off.png");
    /** 开启态：NBT 字样。 */
    private static final ResourceLocation ICON_ON =
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "gui/tabs/nbt_on.png");

    /** 左侧栏 y：电力页签在 137，26 高的页签正好贴在其上方。 */
    private static final int TAB_Y = 111;

    public GuiDrygmyNbtTab(IGuiWrapper gui, IDrygmyLootNbt tile) {
        super(gui, TAB_Y,
                () -> tile.isLootNbtEnabled() ? ICON_ON : ICON_OFF,
                () -> Component.translatable(tile.isLootNbtEnabled()
                        ? "mekars.drygmy.tab.loot_nbt.on_hint"
                        : "mekars.drygmy.tab.loot_nbt.off_hint"),
                () -> PacketDistributor.sendToServer(
                        new SetDrygmyNbtPayload(tile.getBlockPos(), !tile.isLootNbtEnabled())));
    }
}
