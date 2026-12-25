package com.jorgen233.mekars.gear;

import com.hollingsworth.arsnouveau.api.perk.PerkAttributes;
import com.jorgen233.mekars.Config;
import mekanism.api.gear.ICustomModule;
import mekanism.api.gear.IModule;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;

/** 魔力提升单元：为穿戴者增加最大魔力。 */
public class ManaBoostUnit implements ICustomModule<ManaBoostUnit> {
    public ManaBoostUnit(IModule<ManaBoostUnit> module) {
    }

    @Override
    public void adjustAttributes(IModule<ManaBoostUnit> module, ItemAttributeModifierEvent event) {
        ManaUnitAttributes.addModifier(module, event, "mana_boost_unit",
                PerkAttributes.MAX_MANA, 40.0D, Config.manaBoostMaxPerPiece);
    }
}
