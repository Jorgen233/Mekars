package com.jorgen233.mekars.client.emi;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.client.recipeviewer.RecipeViewerDrawables;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * EMI 配方适配的公共工具：物品栈转 EMI 原料、槽位贴图与坐标换算、tooltip 与合成 id。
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

    public static ClientTooltipComponent textTooltip(Component component) {
        return ClientTooltipComponent.create(component.getVisualOrderText());
    }

    /**
     * 按与 JEI 相同的「物品位置」坐标添加槽底贴图。
     *
     * <p>EMI 的 SlotWidget 自带 18×18 贴图绘制，但固定按 256×256 图集算 UV，直接用 18×18 的 Mek 槽贴图会采样错误；
     * 所以槽底统一用 DrawableWidget 显式按 18×18 尺寸绘制，物品槽再关闭 EMI 默认槽底叠在上面。</p>
     */
    public static void addSlotBackground(WidgetHolder widgets, ResourceLocation texture, int itemX, int itemY) {
        int x = itemX + RecipeViewerDrawables.SLOT_OFFSET;
        int y = itemY + RecipeViewerDrawables.SLOT_OFFSET;
        int size = RecipeViewerDrawables.SLOT_SIZE;
        widgets.addDrawable(x, y, size, size, (graphics, mouseX, mouseY, delta) ->
                graphics.blit(texture, 0, 0, 0, 0, size, size, size, size));
    }

    /** 在已画好的槽底上添加物品槽。 */
    public static SlotWidget addSlotOnly(WidgetHolder widgets, EmiIngredient ingredient, int itemX, int itemY) {
        return widgets.addSlot(ingredient,
                itemX + RecipeViewerDrawables.SLOT_OFFSET, itemY + RecipeViewerDrawables.SLOT_OFFSET)
                .drawBack(false);
    }

    /** 添加槽底与物品槽。 */
    public static SlotWidget addSlot(WidgetHolder widgets, ResourceLocation background,
                                     EmiIngredient ingredient, int itemX, int itemY) {
        addSlotBackground(widgets, background, itemX, itemY);
        return addSlotOnly(widgets, ingredient, itemX, itemY);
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
