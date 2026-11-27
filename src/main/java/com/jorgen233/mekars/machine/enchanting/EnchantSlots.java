package com.jorgen233.mekars.machine.enchanting;

import com.jorgen233.mekars.machine.source.SourceItems;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.common.inventory.slot.BasicInventorySlot;
import net.minecraft.world.item.ItemStack;

import java.util.function.BooleanSupplier;

/**
 * 魔源附魔室的三种槽位。
 *
 * <p>{@link BasicInventorySlot} 的构造器是 protected，所以每类槽位都在这里落一个子类，
 * 由静态工厂方法暴露给机器；谓词统一带 {@link AutomationType}，这样「玩家随时能放取、自动化受限」
 * 可以写在同一个槽位上。</p>
 *
 * <p><b>注意参数顺序</b>：{@code BasicInventorySlot(int limit, canExtract, canInsert, validator, …)}，
 * 先「能否抽出」再「能否插入」，写反会变成「管道只许抽、不许插」。</p>
 */
public final class EnchantSlots {

    /**
     * 红格：每格 1 件，黄格放好 reagent 之后整列锁定，锁定期间只允许玩家手动插入；
     * 取出始终只允许玩家（管道抽不走原料）。
     *
     * @param locked 该列是否已锁定（按单元读，每帧现算）
     */
    public static BasicInventorySlot input(IContentsListener listener, int x, int y, BooleanSupplier locked) {
        return new InputSlot(listener, x, y, locked);
    }

    /** 黄格：每格 1 件，插入不限来源（锁定后本格已满），取出只允许玩家。 */
    public static BasicInventorySlot reagent(IContentsListener listener, int x, int y) {
        return new ReagentSlot(listener, x, y);
    }

    /** 魔源罐槽：只收魔源罐，且只允许玩家手动放取。 */
    public static BasicInventorySlot jar(IContentsListener listener, int x, int y) {
        return new JarSlot(listener, x, y);
    }

    /** 能不能放进罐槽：按 {@code mekars:enchanting_room_jars} 标签判定（含创造源罐）。 */
    public static boolean isEnchantingRoomJar(ItemStack stack) {
        return !stack.isEmpty() && stack.is(SourceItems.ENCHANTING_ROOM_JARS);
    }

    private EnchantSlots() {
    }

    private static class InputSlot extends BasicInventorySlot {

        private InputSlot(IContentsListener listener, int x, int y, BooleanSupplier locked) {
            super(1,
                    // 抽出：只允许玩家（管道抽不走基座物品）
                    (stack, automation) -> automation == AutomationType.MANUAL,
                    // 插入：玩家随时可以；自动化在该列锁定时一律拒绝
                    (stack, automation) -> automation == AutomationType.MANUAL || !locked.getAsBoolean(),
                    stack -> !stack.isEmpty(),
                    listener, x, y);
        }
    }

    private static class ReagentSlot extends BasicInventorySlot {

        private ReagentSlot(IContentsListener listener, int x, int y) {
            super(1,
                    // 抽出：只允许玩家
                    (stack, automation) -> automation == AutomationType.MANUAL,
                    // 插入：玩家与自动化都可以（锁定后本格已满，自然插不进来）
                    (stack, automation) -> !stack.isEmpty(),
                    stack -> !stack.isEmpty(),
                    listener, x, y);
        }
    }

    private static class JarSlot extends BasicInventorySlot {

        private JarSlot(IContentsListener listener, int x, int y) {
            super((stack, automation) -> automation == AutomationType.MANUAL,
                    (stack, automation) -> automation == AutomationType.MANUAL,
                    EnchantSlots::isEnchantingRoomJar,
                    listener, x, y);
        }
    }
}