package com.jorgen233.mekars.machine.source;

import com.jorgen233.mekars.Config;
import com.jorgen233.mekars.MekArsMod;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.common.inventory.container.slot.ContainerSlotType;
import mekanism.common.inventory.slot.BasicInventorySlot;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * 机器的魔源槽。
 *
 * <p>同一个槽类同时承担两种用途：</p>
 * <ul>
 *   <li><b>魔源输入槽</b>（灌注机、灌注工厂、德格米模拟仓、模拟工厂、魔源发电机）：
 *       接受魔源宝石、魔源宝石块、富集魔源宝石、带 {@code ars_nouveau:block_fill_contents}
 *       数据组件的容器，以及创造源罐；只允许玩家手动取出，自动化可插入。</li>
 *   <li><b>仅源罐槽</b>（附魔室、附魔工厂）：只接受 {@code mekars:enchanting_room_jars}
 *       标签内的源罐，且只允许玩家手动放取。</li>
 * </ul>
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

    /** 是否仅收源罐的槽（附魔室）；影响源罐抽空后是移除组件还是写 0。 */
    private final boolean jarOnly;

    /** 源罐被拿走 / 换掉时的回调；为 null 表示该机器不关心离槽事件。 */
    @Nullable
    private final Consumer<ItemStack> onJarRemoved;

    /** 判断当前槽内物品是否算「源罐」（按模式区分）。 */
    private final Predicate<ItemStack> jarDetector;

    /** 魔源输入槽（普通槽底纹）。 */
    public static SourceSlot sourceInput(IContentsListener listener, int x, int y) {
        return sourceInput(listener, x, y, ContainerSlotType.NORMAL);
    }

    /** 魔源输入槽（指定槽框类型，例如灌注机的黄色 EXTRA 槽）。 */
    public static SourceSlot sourceInput(IContentsListener listener, int x, int y, ContainerSlotType slotType) {
        return sourceInput(listener, x, y, slotType, null);
    }

    /** 魔源输入槽，并可选地在源罐离槽时通知机器。 */
    public static SourceSlot sourceInput(IContentsListener listener, int x, int y, ContainerSlotType slotType,
                                         @Nullable Consumer<ItemStack> onJarRemoved) {
        SourceSlot slot = new SourceSlot(listener, x, y, false, onJarRemoved);
        slot.setSlotType(slotType);
        return slot;
    }

    /** 仅源罐槽（附魔室）：只收指定标签内的源罐，玩家手动放取。 */
    public static SourceSlot jarOnly(IContentsListener listener, int x, int y, Consumer<ItemStack> onRemoved) {
        return new SourceSlot(listener, x, y, true, onRemoved);
    }

    private SourceSlot(IContentsListener listener, int x, int y, boolean jarOnly,
                       @Nullable Consumer<ItemStack> onJarRemoved) {
        super((stack, automationType) -> automationType == AutomationType.MANUAL,
                (stack, automationType) -> jarOnly ? automationType == AutomationType.MANUAL : isSourceItem(stack),
                jarOnly ? SourceSlot::isEnchantingRoomJar : SourceSlot::isSourceItem,
                listener, x, y);
        this.jarOnly = jarOnly;
        this.onJarRemoved = onJarRemoved;
        this.jarDetector = jarOnly ? SourceSlot::isEnchantingRoomJar : SourceSlot::isSourceContainer;
    }

    /** 能不能放进仅源罐槽：按 {@code mekars:enchanting_room_jars} 标签判定（含创造源罐）。 */
    public static boolean isEnchantingRoomJar(ItemStack stack) {
        return !stack.isEmpty() && stack.is(SourceItems.ENCHANTING_ROOM_JARS);
    }

    /** 槽里的物品能否提供魔源。 */
    public static boolean isSourceItem(ItemStack stack) {
        return !stack.isEmpty() && (CreativeSourceJar.is(stack) || getConversionValue(stack) > 0 || SourceJarContents.get(stack) > 0);
    }

    /** 离槽时需要通知的是不是「源罐类」容器（创造源罐、源罐标签物品或带储量的容器）。 */
    private static boolean isSourceContainer(ItemStack stack) {
        return !stack.isEmpty()
                && (CreativeSourceJar.is(stack) || stack.is(SourceItems.JARS) || SourceJarContents.get(stack) > 0);
    }

    /**
     * 整件物品的魔源折算值：魔源宝石一枚 {@code sourcePerGem}，宝石块四倍，富集魔源宝石八倍。
     *
     * @return 0 表示不是这几种物品
     */
    public static int getConversionValue(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        int perGem = Math.max(0, Config.sourcePerGem);
        if (SOURCE_GEM.equals(id)) {
            return perGem;
        }
        if (SOURCE_GEM_BLOCK.equals(id)) {
            return perGem * 4;
        }
        if (ENRICHED_SOURCE_GEM.equals(id)) {
            return perGem * 8;
        }
        return 0;
    }

    /** 把容器内的存量改写成 {@code amount}（就地改数据组件，物品本身保留）。 */
    public void setJarAmount(int amount) {
        if (current.isEmpty()) {
            return;
        }
        SourceJarContents.set(current, amount);
        onContentsChanged();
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
            if (moved >= jarAmount) {
                if (jarOnly) {
                    // 附魔室的罐槽沿用「抽空即移除存量组件」，空罐物品保持干净
                    SourceJarContents.clear(stack);
                    onContentsChanged();
                } else {
                    setJarAmount(0);
                }
            } else {
                setJarAmount(jarAmount - moved);
            }
            return current + moved;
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
        boolean wasJar = jarDetector.test(getStack());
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
        boolean wasJar = jarDetector.test(previous);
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
