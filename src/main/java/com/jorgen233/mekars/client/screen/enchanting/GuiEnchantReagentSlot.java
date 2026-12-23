package com.jorgen233.mekars.client.screen.enchanting;

import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.slot.GuiSlot;
import mekanism.client.gui.element.slot.SlotType;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

/** 附魔室 / 工厂的 reagent 槽底：随锁定开关在输入2（暗橙）与输入（红）之间切换。 */
final class GuiEnchantReagentSlot extends GuiSlot {

    private final Supplier<SlotType> slotType;

    GuiEnchantReagentSlot(IGuiWrapper gui, int x, int y, Supplier<SlotType> slotType) {
        super(slotType.get(), gui, x, y);
        this.slotType = slotType;
    }

    @Override
    protected ResourceLocation getResource() {
        return slotType.get().getTexture();
    }
}
