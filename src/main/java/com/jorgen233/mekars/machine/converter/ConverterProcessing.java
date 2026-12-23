package com.jorgen233.mekars.machine.converter;

import com.jorgen233.mekars.machine.tick.EnergyOps;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.inventory.slot.BasicInventorySlot;
import net.minecraft.world.item.ItemStack;

/**
 * 魔源提炼机与提炼工厂共用的稳定加工原语。
 */
public final class ConverterProcessing {

    private ConverterProcessing() {
    }

    /** 支付一步加工能耗；不足时已回滚并返回 {@code false}。 */
    public static boolean spendTickEnergy(MachineEnergyContainer<?> energy, long perTick) {
        return EnergyOps.tryConsumeStep(energy, perTick) >= 0L;
    }

    /**
     * 完成一件转化：消耗 1 个输入并把折算值写进魔源缓存（按上限夹紧）。
     *
     * @return 完成后的魔源缓存值
     */
    public static int finishOne(BasicInventorySlot inputSlot, int value, int currentSource, int capacity) {
        ItemStack input = inputSlot.getStack();
        if (!input.isEmpty()) {
            // 用 unchecked 写入：余料（例如空桶）不满足输入谓词，但必须能留在槽里；
            // 扣料也必须真正生效，否则会变成「料没少、魔源一直涨」。
            inputSlot.setStackUnchecked(ConverterSourceValues.afterConsumption(input));
        }
        return ConverterSourceMath.addClamped(currentSource, value, capacity);
    }
}
