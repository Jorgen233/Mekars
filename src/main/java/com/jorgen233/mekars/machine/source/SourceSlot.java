package com.jorgen233.mekars.machine.source;

import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.machine.converter.ConverterSourceMath;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.common.inventory.container.slot.ContainerSlotType;
import mekanism.common.inventory.slot.BasicInventorySlot;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.math.BigInteger;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * 机器的魔源输入槽（灌注机、灌注工厂、德格米模拟仓、模拟工厂、魔源发电机、附魔室与附魔工厂）。
 *
 * <p>接受魔源宝石、魔源宝石块、富集魔源宝石、带 {@code ars_nouveau:block_fill_contents}
 * 数据组件的容器，以及创造源罐；只允许玩家手动取出，自动化可插入。含罐容量的机器使用
 * {@link #capacityInput}，额外接受无存量的普通源罐。</p>
 *
 * <p>物品不会被自动弹出：宝石按整枚折算，源罐留在槽里被逐 tick 抽干，每 tick 最多把
 * {@value SourceJarTransferBudget#PER_TICK} 点魔源搬进机器缓存；空罐同样留在原位等玩家取回。</p>
 *
 * <p>源罐被拿走或换成别的物品时，通过可选的 {@code onJarRemoved} 回调通知机器
 * （参数是原来那只罐子的物品实例）。拿走走 {@code extractItem}，放进来 / 换罐走
 * {@code setStackUnchecked}，两条路径都要接，否则会漏掉拿走的情形。</p>
 */
public final class SourceSlot extends BasicInventorySlot {

    /** 魔源宝石的注册键（按注册键比较，不硬引用 Ars 的物品类）。 */
    private static final ResourceLocation SOURCE_GEM = ResourceLocation.fromNamespaceAndPath("ars_nouveau", "source_gem");

    /** 魔源宝石块的注册键。 */
    private static final ResourceLocation SOURCE_GEM_BLOCK =
            ResourceLocation.fromNamespaceAndPath("ars_nouveau", "source_gem_block");

    /** 富集魔源宝石的注册键（本模组物品，由 Mek 富集配方产出）。 */
    private static final ResourceLocation ENRICHED_SOURCE_GEM =
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "enriched_source_gem");

    /** 没有可搬的魔源时 {@link #feed(int, int, long)} 的返回值。 */
    public static final int NOTHING_FED = -1;

    /** 魔源罐与本机器之间的每 tick 搬运额度。 */
    private final SourceJarTransferBudget jarTransferBudget = new SourceJarTransferBudget();

    /** 源罐被拿走 / 换掉时的回调；为 null 表示该机器不关心离槽事件。 */
    @Nullable
    private final Consumer<ItemStack> onJarRemoved;

    /** 魔源输入槽（普通槽底纹）。 */
    public static SourceSlot sourceInput(IContentsListener listener, int x, int y) {
        return sourceInput(listener, x, y, ContainerSlotType.NORMAL);
    }

    /** 魔源输入槽（指定槽框类型，例如灌注机 / 附魔室的黄色 EXTRA 槽）。 */
    public static SourceSlot sourceInput(IContentsListener listener, int x, int y, ContainerSlotType slotType) {
        return sourceInput(listener, x, y, slotType, null);
    }

    /** 魔源输入槽，并可选地在源罐离槽时通知机器。 */
    public static SourceSlot sourceInput(IContentsListener listener, int x, int y, ContainerSlotType slotType,
                                         @Nullable Consumer<ItemStack> onJarRemoved) {
        return create(listener, x, y, slotType, onJarRemoved, SourceSlot::isSourceItem);
    }

    /**
     * 含罐容量的魔源输入槽：在普通魔源物品之外，空源罐也允许放入，以便把罐容量计入缓存上限。
     *
     * <p>发电机等不把罐容量计入缓存的机器继续使用 {@link #sourceInput}，不接受空罐。</p>
     */
    public static SourceSlot capacityInput(IContentsListener listener, int x, int y, ContainerSlotType slotType,
                                           @Nullable Consumer<ItemStack> onJarRemoved) {
        return create(listener, x, y, slotType, onJarRemoved, SourceSlot::isCapacitySourceItem);
    }

    private static SourceSlot create(IContentsListener listener, int x, int y, ContainerSlotType slotType,
                                     @Nullable Consumer<ItemStack> onJarRemoved, Predicate<ItemStack> validity) {
        SourceSlot slot = new SourceSlot(listener, x, y, onJarRemoved, validity);
        slot.setSlotType(slotType);
        return slot;
    }

    private SourceSlot(IContentsListener listener, int x, int y,
                       @Nullable Consumer<ItemStack> onJarRemoved, Predicate<ItemStack> validity) {
        super((stack, automationType) -> automationType == AutomationType.MANUAL,
                (stack, automationType) -> validity.test(stack),
                validity,
                listener, x, y);
        this.onJarRemoved = onJarRemoved;
    }

    /** 槽里的物品能否提供魔源。 */
    public static boolean isSourceItem(ItemStack stack) {
        return !stack.isEmpty() && (CreativeSourceJar.is(stack) || getConversionValue(stack) > 0 || SourceJarContents.get(stack) > 0);
    }

    /** 含罐容量槽可放入的物品：普通魔源物品，或任一无存量的源罐。 */
    public static boolean isCapacitySourceItem(ItemStack stack) {
        return isSourceItem(stack) || SourceItems.isJar(stack);
    }

    /**
     * 整件物品的魔源折算值：魔源宝石一枚 {@code sourcePerGem}，宝石块四倍，富集魔源宝石八倍。
     *
     * @return 0 表示不是这几种物品
     */
    public static int getConversionValue(ItemStack stack) {
        return ConverterSourceMath.clampToInt(getConversionValueExact(stack));
    }

    /**
     * 整件物品的精确魔源折算值，不经过 {@code int} 截断。
     *
     * @return 不是这几种物品时为 0
     */
    public static BigInteger getConversionValueExact(ItemStack stack) {
        if (stack.isEmpty()) {
            return BigInteger.ZERO;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        long perGem = Math.max(0, Config.sourcePerGem);
        if (SOURCE_GEM.equals(id)) {
            return BigInteger.valueOf(perGem);
        }
        if (SOURCE_GEM_BLOCK.equals(id)) {
            return BigInteger.valueOf(perGem).multiply(BigInteger.valueOf(4));
        }
        if (ENRICHED_SOURCE_GEM.equals(id)) {
            return BigInteger.valueOf(perGem).multiply(BigInteger.valueOf(8));
        }
        return BigInteger.ZERO;
    }

    /**
     * 把槽里的魔源搬进机器缓存。
     *
     * <p>容器逐 tick 抽干，每 tick 最多搬运 {@value SourceJarTransferBudget#PER_TICK} 点，
     * 同时受缓存上限限制；宝石与宝石块按整件折算，装得下才消耗，避免溢出浪费。</p>
     *
     * @param current  当前缓存
     * @param capacity 缓存上限
     * @param gameTime 当前游戏时间，用于重置每 tick 额度
     * @return 搬运后的缓存值；没有可搬的东西时返回 {@link #NOTHING_FED}
     */
    public int feed(int current, int capacity, long gameTime) {
        if (isEmpty() || current >= capacity) {
            return NOTHING_FED;
        }
        ItemStack stack = getStack();
        if (CreativeSourceJar.is(stack)) {
            // 创造魔源罐：直接灌满缓存，罐子留在槽里
            return capacity;
        }
        int jarAmount = SourceJarContents.get(stack);
        if (jarAmount > 0) {
            int moved = Math.min(jarAmount, capacity - current);
            moved = jarTransferBudget.take(moved, gameTime);
            if (moved <= 0) {
                return NOTHING_FED;
            }
            // 抽空后空罐仍留在槽里，由玩家自己取回
            int taken = SourceJarContents.take(stack, moved);
            if (taken <= 0) {
                return NOTHING_FED;
            }
            onContentsChanged();
            return current + taken;
        }
        int value = getConversionValue(stack);
        if (value > 0 && current + value <= capacity) {
            shrinkStack(1, Action.EXECUTE);
            return current + value;
        }
        return NOTHING_FED;
    }

    /** 玩家「拿走」走 {@code extractItem}，槽里的栈是被 shrink 掉的，不会经过 {@code setStackUnchecked}。 */
    @Override
    public ItemStack extractItem(int amount, Action action, AutomationType automationType) {
        boolean wasJar = SourceItems.isSourceContainer(getStack());
        ItemStack extracted = super.extractItem(amount, action, automationType);
        if (action.execute() && wasJar && !extracted.isEmpty()) {
            notifyJarRemoved(extracted);
        }
        return extracted;
    }

    /** 「放进来 / 换罐」走 {@code setStackUnchecked}，被替换掉的源罐在这里通知。 */
    @Override
    public void setStackUnchecked(ItemStack stack) {
        ItemStack previous = getStack();
        boolean wasJar = SourceItems.isSourceContainer(previous);
        super.setStackUnchecked(stack);
        if (wasJar && stack != previous) {
            notifyJarRemoved(previous);
        }
    }

    private void notifyJarRemoved(ItemStack removed) {
        if (onJarRemoved != null && !removed.isEmpty()) {
            onJarRemoved.accept(removed);
        }
    }
}
