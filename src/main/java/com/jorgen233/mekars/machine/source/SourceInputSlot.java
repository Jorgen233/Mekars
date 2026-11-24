package com.jorgen233.mekars.machine.source;

import com.hollingsworth.arsnouveau.common.items.data.BlockFillContents;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import com.jorgen233.mekars.Config;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.common.inventory.slot.BasicInventorySlot;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * 发电机的魔源输入槽。
 *
 * <p>接受三类物品：魔源宝石、魔源宝石块、以及任何带 {@code ars_nouveau:block_fill_contents}
 * 数据组件的容器（Ars 的源罐就是这一类，其他模组只要复用同一个组件、装上更大的容量也一样认得）。</p>
 *
 * <p>物品不会被自动消耗或弹出：宝石由机器按整枚折算，源罐留在槽里被逐 tick 抽干，
 * 空罐同样留在原位等玩家取回。因此只有玩家手动（{@link AutomationType#MANUAL}）能取走物品，
 * 漏斗/管道既插不进来也抽不出去。</p>
 */
public class SourceInputSlot extends BasicInventorySlot {

    /** 魔源宝石的注册键（按注册键比较，不硬引用 Ars 的物品类）。 */
    private static final ResourceLocation SOURCE_GEM = ResourceLocation.fromNamespaceAndPath("ars_nouveau", "source_gem");

    /** 魔源宝石块的注册键。 */
    private static final ResourceLocation SOURCE_GEM_BLOCK =
            ResourceLocation.fromNamespaceAndPath("ars_nouveau", "source_gem_block");

    public static SourceInputSlot at(IContentsListener listener, int x, int y) {
        return new SourceInputSlot(listener, x, y);
    }

    private SourceInputSlot(IContentsListener listener, int x, int y) {
        super((stack, automationType) -> automationType == AutomationType.MANUAL,
                (stack, automationType) -> isSourceItem(stack),
                SourceInputSlot::isSourceItem,
                listener, x, y);
    }

    /** 槽里的物品能否提供魔源（含只剩空壳的源罐以外的一切）。 */
    public static boolean isSourceItem(ItemStack stack) {
        return !stack.isEmpty() && (getConversionValue(stack) > 0 || getJarAmount(stack) > 0);
    }

    /**
     * 整件物品的魔源折算值：魔源宝石一枚 {@code sourcePerGem}，宝石块四倍。
     *
     * @return 0 表示不是这两种物品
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
        return 0;
    }

    /** 物品作为魔源容器还能提供多少魔源（没有该数据组件就是 0）。 */
    public static int getJarAmount(ItemStack stack) {
        if (stack.isEmpty() || !stack.has(DataComponentRegistry.BLOCK_FILL_CONTENTS)) {
            return 0;
        }
        return Math.max(0, BlockFillContents.get(stack));
    }

    /** 把容器内的存量改写成 {@code amount}（就地改数据组件，物品本身保留）。 */
    public void setJarAmount(int amount) {
        if (current.isEmpty()) {
            return;
        }
        current.set(DataComponentRegistry.BLOCK_FILL_CONTENTS, new BlockFillContents(Math.max(0, amount)));
        onContentsChanged();
    }
}