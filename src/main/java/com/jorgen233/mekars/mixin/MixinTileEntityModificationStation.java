package com.jorgen233.mekars.mixin;

import com.hollingsworth.arsnouveau.api.perk.IPerk;
import com.hollingsworth.arsnouveau.api.registry.PerkRegistry;
import com.hollingsworth.arsnouveau.common.items.PerkItem;
import com.hollingsworth.arsnouveau.common.items.data.ArmorPerkHolder;
import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.registry.ModDataComponents;
import com.jorgen233.mekars.registry.ModModules;
import mekanism.api.gear.IModuleContainer;
import mekanism.api.gear.IModuleHelper;
import mekanism.api.gear.ModuleData;
import mekanism.common.inventory.slot.InputInventorySlot;
import mekanism.common.tile.TileEntityModificationStation;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 改动台成功拆下法术纤维单元后，把暂存的纤维作为 Ars 纤维物品退回玩家。 */
@Mixin(value = TileEntityModificationStation.class, remap = false)
public class MixinTileEntityModificationStation {
    @Shadow
    public InputInventorySlot containerSlot;

    @Unique
    private int mekars$fiberUnitCountBefore;

    @Inject(method = "removeModule", at = @At("HEAD"))
    private void mekars$captureFiberUnitCount(Player player, Holder<ModuleData<?>> type, boolean removeAll,
            CallbackInfo ci) {
        ItemStack stack = containerSlot.getStack();
        IModuleContainer container = IModuleHelper.INSTANCE.getModuleContainer(stack);
        mekars$fiberUnitCountBefore = container == null ? 0 : container.installedCount(type);
    }

    @Inject(method = "removeModule", at = @At("RETURN"))
    private void mekars$returnStoredFibers(Player player, Holder<ModuleData<?>> type, boolean removeAll,
            CallbackInfo ci) {
        if (mekars$fiberUnitCountBefore <= 0
                || !ModModules.SPELL_FIBER_UNIT.isBound()
                || type.value() != ModModules.SPELL_FIBER_UNIT.get()) {
            return;
        }
        ItemStack stack = containerSlot.getStack();
        IModuleContainer container = IModuleHelper.INSTANCE.getModuleContainer(stack);
        if (container != null && container.installedCount(type) >= mekars$fiberUnitCountBefore) {
            return;
        }
        ArmorPerkHolder stored = stack.get(ModDataComponents.STORED_THREADS);
        if (stored == null) {
            return;
        }
        for (IPerk perk : stored.getPerks()) {
            PerkItem perkItem = PerkRegistry.getPerkItemMap().get(perk.getRegistryName());
            if (perkItem == null) {
                MekArsMod.LOGGER.warn("无法退回未知法术纤维 {}，已跳过", perk.getRegistryName());
                continue;
            }
            ItemStack itemStack = new ItemStack(perkItem);
            if (!player.addItem(itemStack)) {
                ItemEntity itemEntity = new ItemEntity(player.level(),
                        player.position().x, player.position().y, player.position().z, itemStack);
                player.level().addFreshEntity(itemEntity);
            }
        }
        stack.remove(ModDataComponents.STORED_THREADS);
        containerSlot.setStack(stack);
    }
}
