package com.jorgen233.mekars.client;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.machine.enchanting.SourceEnchantingRoomTile;
import com.jorgen233.mekars.network.SetEnchantLockPayload;
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.GuiTexturedElement;
import mekanism.client.gui.tooltip.TooltipUtils;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 魔源附魔室与四档附魔工厂左侧栏的「单元锁定」开关页签。
 *
 * <p>与德格米模拟仓的 NBT 开关同款：26×26 页签整张是贴图，控件只按开关状态换图、
 * 左键点击发包，并在悬停时给出当前状态的提示。位置贴在默认电力页签上方。
 * 工厂页面上的这一个页签控制整台机器的全部单元。</p>
 */
public class GuiEnchantLockTab extends GuiTexturedElement {

    private static final ResourceLocation ICON_OFF =
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "gui/tabs/enchant_lock_off.png");
    private static final ResourceLocation ICON_ON =
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "gui/tabs/enchant_lock_on.png");

    private static final int TAB_X = -26;
    private static final int TAB_Y = 111;
    private static final int TAB_SIZE = 26;

    private final SourceEnchantingRoomTile tile;

    public GuiEnchantLockTab(IGuiWrapper gui, SourceEnchantingRoomTile tile) {
        super(ICON_OFF, gui, TAB_X, TAB_Y, TAB_SIZE, TAB_SIZE);
        this.tile = tile;
        updateTooltip(0, 0);
    }

    @Override
    protected ResourceLocation getResource() {
        return tile.isLockEnabled() ? ICON_ON : ICON_OFF;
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
        PacketDistributor.sendToServer(new SetEnchantLockPayload(tile.getBlockPos(), !tile.isLockEnabled()));
    }

    @Override
    public void updateTooltip(int mouseX, int mouseY) {
        setTooltip(TooltipUtils.create(Component.translatable(tile.isLockEnabled()
                ? "mekars.enchant.tab.lock.on_hint"
                : "mekars.enchant.tab.lock.off_hint")));
    }
}
