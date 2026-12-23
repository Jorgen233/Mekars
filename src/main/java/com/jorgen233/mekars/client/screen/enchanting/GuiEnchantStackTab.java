package com.jorgen233.mekars.client.screen.enchanting;

import com.jorgen233.mekars.client.gui.AbstractToggleTexturedTab;
import com.jorgen233.mekars.machine.enchanting.SourceEnchantingRoomTile;
import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.network.SetEnchantStackModePayload;
import mekanism.client.gui.IGuiWrapper;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 魔源附魔室与四档附魔工厂左侧栏的「堆叠档位」页签。
 *
 * <p>贴图是一张 104×26 的横向精灵表，四帧各 26×26，从左到右依次是 1× / 4× / 16× / 64×。
 * 控件按当前档位用 UV 偏移画出对应帧，不拆分贴图；左键循环到下一档，服务端改档后经容器追踪器同步回来。
 * 工厂页面上的这一个页签控制整台机器的全部单元。</p>
 */
public class GuiEnchantStackTab extends AbstractToggleTexturedTab {

    private static final ResourceLocation SHEET =
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "gui/tabs/enchant_stack.png");
    private static final int FRAME_SIZE = TAB_SIZE;
    private static final int SHEET_WIDTH = FRAME_SIZE * 4;
    private static final int SHEET_HEIGHT = FRAME_SIZE;

    /** 左侧栏 y：贴在锁定页签（y = 111）上方。 */
    private static final int TAB_Y = 85;

    private final SourceEnchantingRoomTile tile;

    public GuiEnchantStackTab(IGuiWrapper gui, SourceEnchantingRoomTile tile) {
        super(gui, TAB_Y,
                () -> SHEET,
                () -> Component.translatable("mekars.enchant.tab.stack.hint"),
                () -> PacketDistributor.sendToServer(new SetEnchantStackModePayload(
                        tile.getBlockPos(), tile.getStackMode().next().limit())));
        this.tile = tile;
    }

    @Override
    protected void drawIcon(GuiGraphics guiGraphics) {
        int frame = tile.getStackMode().ordinal();
        guiGraphics.blit(SHEET, relativeX, relativeY,
                (float) (frame * FRAME_SIZE), 0.0F,
                width, height, SHEET_WIDTH, SHEET_HEIGHT);
    }
}
