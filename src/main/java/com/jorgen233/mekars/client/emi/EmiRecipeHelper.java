package com.jorgen233.mekars.client.emi;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.client.recipeviewer.RecipeViewerDrawables;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * EMI 配方适配的公共工具：物品栈转 EMI 原料、按 JEI 槽坐标添加槽位。
 */
public final class EmiRecipeHelper {

    /** 把快照中的候选物品栈转成一个可循环的 EMI 原料。 */
    public static EmiIngredient ingredient(List<ItemStack> stacks) {
        List<EmiStack> emiStacks = emiStacks(stacks);
        if (emiStacks.isEmpty()) {
            return EmiStack.EMPTY;
        }
        if (emiStacks.size() == 1) {
            return emiStacks.getFirst();
        }
        return EmiIngredient.of(emiStacks);
    }

    /** 把快照中的候选物品栈转成 EMI 物品栈列表，过滤空栈。 */
    public static List<EmiStack> emiStacks(List<ItemStack> stacks) {
        List<EmiStack> emiStacks = new ArrayList<>();
        for (ItemStack stack : stacks) {
            if (!stack.isEmpty()) {
                emiStacks.add(EmiStack.of(stack));
            }
        }
        return List.copyOf(emiStacks);
    }

    /**
     * 按与 JEI 相同的「物品位置」坐标添加槽位。
     *
     * <p>JEI 的槽坐标是物品位置，槽框从左上角 -1 处开始画；EMI 的 SlotWidget 以 18×18 槽框左上角定位，
     * 这里统一换算，避免各配方页各写一遍偏移。</p>
     */
    public static SlotWidget addSlot(WidgetHolder widgets, EmiIngredient ingredient, int itemX, int itemY) {
        return widgets.addSlot(ingredient,
                itemX + RecipeViewerDrawables.SLOT_OFFSET, itemY + RecipeViewerDrawables.SLOT_OFFSET);
    }

    /**
     * 本模组配方在 EMI 里的合成 id。
     *
     * <p>EMI 按 id 全局去重，同一配方若沿用数据包 id，会和 Ars / 原版插件注册的同 id 配方冲突；
     * 路径以 {@code /} 开头同时表示它不是配方管理器里的真实配方，EMI 不会反查并报缺失警告。</p>
     */
    public static ResourceLocation syntheticId(String kind, ResourceLocation sourceId) {
        String path = "/" + kind + "/" + sourceId.getNamespace() + "/" + sourceId.getPath();
        return ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, path);
    }

    private EmiRecipeHelper() {
    }
}
