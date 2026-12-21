package com.jorgen233.mekars.machine.enchanting;

import com.jorgen233.mekars.machine.source.SourceItems;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.common.inventory.container.slot.ContainerSlotType;
import mekanism.common.inventory.slot.BasicInventorySlot;
import net.minecraft.world.item.ItemStack;

import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.Predicate;

/**
 * 魔源附魔室的三种槽位。
 *
 * <p>{@link BasicInventorySlot} 的构造器是 protected，所以每类槽位都在这里落一个子类，
 * 由静态工厂方法暴露给机器；谓词统一带 {@link AutomationType}，这样「玩家随时能放取、自动化受限」
 * 可以写在同一个槽位上。</p>
 *
 * <p><b>注意参数顺序</b>：{@code BasicInventorySlot(int limit, canExtract, canInsert, validator, …)}，
 * 先「能否抽出」再「能否插入」，写反会变成「管道只许抽、不许插」。</p>
 *
 * <p>红格与黄格按机器的堆叠档位强制放宽上限：{@link #getLimit(ItemStack)} 直接返回档位值，
 * 不取 {@code min(档位, 原版最大堆叠数)}。蓝格产物槽不受档位影响，容量始终是一组 64。
 * 自动化可以一次抽出整组；玩家手动拿取时仍按物品的原版最大堆叠数封顶（不可堆叠物品一次只拿 1 件），
 * 因此这些槽位必须自己实现抽出逻辑，不能沿用基类对所有来源都按原版上限截断的做法。</p>
 */
public final class EnchantSlots {

    /**
     * 红格：上限随堆叠档位；黄格放好 reagent 之后整列锁定，锁定期间只允许玩家手动插入；
     * 取出始终只允许玩家（管道抽不走原料）。停用格对玩家和自动化都完全拒绝。
     *
     * @param locked 该列是否已锁定（按单元读，每帧现算）
     * @param active 该格是否处于该单元当前的激活前缀内
     * @param limit  当前堆叠档位的槽位上限
     */
    public static BasicInventorySlot input(IContentsListener listener, int x, int y,
                                           BooleanSupplier locked, BooleanSupplier active, IntSupplier limit) {
        return new InputSlot(listener, x, y, locked, active, limit);
    }

    /**
     * reagent 槽：上限随堆叠档位，插入不限来源（未满时自动化也可放入），取出只允许玩家。
     * 锁定开启时挂在「额外」通道，关闭时挂在「输入」通道，槽位谓词本身不区分通道。
     */
    public static BasicInventorySlot reagent(IContentsListener listener, int x, int y, IntSupplier limit) {
        return new ReagentSlot(listener, x, y, limit);
    }

    /**
     * 输出槽：容量始终是 64（一组），不随堆叠档位变化；只允许机器内部写入（自动化与玩家只能抽出）。
     * 语义与 Mek 的 {@code OutputInventorySlot} 一致，只替换容量与抽出上限。
     */
    public static BasicInventorySlot output(IContentsListener listener, int x, int y) {
        return new EnchantedOutputSlot(listener, x, y);
    }

    /**
     * 魔源罐槽：只收魔源罐，且只允许玩家手动放取。
     *
     * @param onRemoved 槽里的罐子被拿走或换成别的物品时回调，参数是<b>原来那只罐子的物品实例</b>
     *                  （拿走时它就是玩家手里那一个，可以直接把溢出的魔源写回去）
     */
    public static BasicInventorySlot jar(IContentsListener listener, int x, int y, Consumer<ItemStack> onRemoved) {
        return new JarSlot(listener, x, y, onRemoved);
    }

    /** 能不能放进罐槽：按 {@code mekars:enchanting_room_jars} 标签判定（含创造源罐）。 */
    public static boolean isEnchantingRoomJar(ItemStack stack) {
        return !stack.isEmpty() && stack.is(SourceItems.ENCHANTING_ROOM_JARS);
    }

    private EnchantSlots() {
    }

    /**
     * 按档位而非原版上限工作的槽位基类。
     *
     * <p>{@link BasicInventorySlot#extractItem} 会把一次抽出量压到物品的原版最大堆叠数，
     * 自动化因此无法一次拿走 64 个末影珍珠或 64 件盔甲；而玩家手动拿取又必须保持原版手感，
     * 不能一次拿走超过默认堆叠数量的物品。所以这里用同一份可抽出谓词重新实现抽出：
     * 自动化按槽内实际数量和请求量截断，手动拿取再按物品原版最大堆叠数封顶。</p>
     */
    private abstract static class LimitedSlot extends BasicInventorySlot {

        private final IntSupplier limit;
        private final BiPredicate<ItemStack, AutomationType> extractPredicate;

        private LimitedSlot(BiPredicate<ItemStack, AutomationType> canExtract,
                            BiPredicate<ItemStack, AutomationType> canInsert,
                            Predicate<ItemStack> validator,
                            IntSupplier limit, IContentsListener listener, int x, int y) {
            super(1, canExtract, canInsert, validator, listener, x, y);
            this.limit = limit;
            this.extractPredicate = canExtract;
        }

        @Override
        public int getLimit(ItemStack stack) {
            return Math.max(1, limit.getAsInt());
        }

        @Override
        public ItemStack extractItem(int amount, Action action, AutomationType automationType) {
            ItemStack current = getStack();
            if (current.isEmpty() || amount < 1 || !extractPredicate.test(current, automationType)) {
                return ItemStack.EMPTY;
            }
            int toExtract = Math.min(amount, current.getCount());
            if (automationType == AutomationType.MANUAL) {
                // 玩家手动拿取保持原版上限：不可堆叠物品一次只拿 1 件，末影珍珠一次最多 16 件
                toExtract = Math.min(toExtract, Math.max(1, current.getMaxStackSize()));
            }
            ItemStack extracted = current.copyWithCount(toExtract);
            if (action.execute()) {
                ItemStack remaining = current.copy();
                remaining.shrink(toExtract);
                setStackUnchecked(remaining);
            }
            return extracted;
        }
    }

    private static class InputSlot extends LimitedSlot {

        private InputSlot(IContentsListener listener, int x, int y, BooleanSupplier locked, BooleanSupplier active,
                          IntSupplier limit) {
            super(
                    // 抽出：只允许玩家（管道抽不走基座物品）
                    (stack, automation) -> active.getAsBoolean() && automation == AutomationType.MANUAL,
                    // 插入：玩家随时可以；自动化在该列锁定时一律拒绝
                    (stack, automation) -> active.getAsBoolean()
                            && (automation == AutomationType.MANUAL || !locked.getAsBoolean()),
                    stack -> !stack.isEmpty(),
                    limit, listener, x, y);
        }
    }

    private static class ReagentSlot extends LimitedSlot {

        private ReagentSlot(IContentsListener listener, int x, int y, IntSupplier limit) {
            super(
                    // 抽出：只允许玩家
                    (stack, automation) -> automation == AutomationType.MANUAL,
                    // 插入：玩家与自动化都可以（满后自然插不进来）
                    (stack, automation) -> !stack.isEmpty(),
                    stack -> !stack.isEmpty(),
                    limit, listener, x, y);
        }
    }

    private static class EnchantedOutputSlot extends LimitedSlot {

        private EnchantedOutputSlot(IContentsListener listener, int x, int y) {
            super(
                    // 抽出：任何来源都可以
                    (stack, automation) -> true,
                    // 插入：只允许机器内部写入
                    (stack, automation) -> automation == AutomationType.INTERNAL,
                    stack -> !stack.isEmpty(),
                    () -> 64, listener, x, y);
            setSlotType(ContainerSlotType.OUTPUT);
        }
    }

    private static class JarSlot extends BasicInventorySlot {

        private final Consumer<ItemStack> onRemoved;

        private JarSlot(IContentsListener listener, int x, int y, Consumer<ItemStack> onRemoved) {
            super((stack, automation) -> automation == AutomationType.MANUAL,
                    (stack, automation) -> automation == AutomationType.MANUAL,
                    EnchantSlots::isEnchantingRoomJar,
                    listener, x, y);
            this.onRemoved = onRemoved;
        }

        /**
         * 罐子被拿走 / 换掉时通知机器：拿走的罐子还要接住机器缓存里溢出的魔源。
         *
         * <p>两条路径都要接：玩家「拿走」走的是 {@code extractItem}（Mek 的容器槽 {@code remove(int)}
         * 直接调它，槽里的栈是被 shrink 掉的，不会经过 {@code setStackUnchecked}）；
         * 「放进来 / 换罐」才走 {@code setStackUnchecked}。只挂后面那条会漏掉拿走的情形。</p>
         */
        @Override
        public ItemStack extractItem(int amount, Action action, AutomationType automationType) {
            boolean wasJar = isEnchantingRoomJar(getStack());
            ItemStack extracted = super.extractItem(amount, action, automationType);
            if (action.execute() && wasJar && !extracted.isEmpty()) {
                onRemoved.accept(extracted);
            }
            return extracted;
        }

        @Override
        public void setStackUnchecked(ItemStack stack) {
            ItemStack previous = getStack();
            boolean wasJar = isEnchantingRoomJar(previous);
            super.setStackUnchecked(stack);
            if (wasJar && stack != previous) {
                onRemoved.accept(previous);
            }
        }
    }
}
