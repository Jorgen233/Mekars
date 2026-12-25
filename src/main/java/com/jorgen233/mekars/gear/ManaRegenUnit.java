package com.jorgen233.mekars.gear;

import com.hollingsworth.arsnouveau.api.perk.PerkAttributes;
import com.jorgen233.mekars.Config;
import mekanism.api.gear.ICustomModule;
import mekanism.api.gear.IModule;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;

/** 魔力回复单元：为穿戴者增加魔力再生。 */
public class ManaRegenUnit implements ICustomModule<ManaRegenUnit> {
    public ManaRegenUnit(IModule<ManaRegenUnit> module) {
    }

    @Override
    public void adjustAttributes(IModule<ManaRegenUnit> module, ItemAttributeModifierEvent event) {
        ManaUnitAttributes.addModifier(module, event, "mana_regen_unit",
                PerkAttributes.MANA_REGEN_BONUS, 1.0D, Config.manaRegenMaxPerPiece);
    }
}
