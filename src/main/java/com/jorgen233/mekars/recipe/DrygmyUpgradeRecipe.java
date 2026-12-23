package com.jorgen233.mekars.recipe;

import com.jorgen233.mekars.machine.drygmy.DrygmyItemSlots;
import com.jorgen233.mekars.registry.ModRecipeSerializers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 德格米模拟工厂的「工作台升级」配方：图案与材料照灌注工厂的升级配方，产物是本模组的工厂。
 *
 * <p>状态搬迁的三层见 {@link AbstractMachineUpgradeRecipe}；本类只负责槽内物品的角色映射——
 * {@code mekanism:items} 按「输入罐 / 产物格 / 魔源槽 / 能量槽」搬过去，见 {@link DrygmyItemSlots}
 * （模拟仓是 1 罐 + 6 产物，工厂是 N 罐 + 6N 产物，两类顺序不同故不能按下标照搬）。</p>
 *
 * <p>魔源、各槽进度与 NBT 开关都在 {@code mekars:machine_state} 里，由基类整份照搬，
 * 所以升档后进度从原来的槽位继续、多出来的槽从 0 开始。</p>
 */
public class DrygmyUpgradeRecipe extends AbstractMachineUpgradeRecipe {

    public DrygmyUpgradeRecipe(ShapedRecipe internal) {
        super(internal);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.DRYGMY_UPGRADE.get();
    }

    /**
     * 槽内物品按角色搬迁。
     *
     * <p>只在新旧布局都能认出时才搬；目标布局的格子数必须与目标方块实体的槽位数一致，
     * 否则装回时 Mek 的 {@code applyInventorySlots} 会因长度不等整份丢弃。</p>
     */
    @Override
    @Nullable
    protected List<ItemStack> remapContents(ItemStack source, ItemStack output, List<ItemStack> contents) {
        DrygmyItemSlots from = DrygmyItemSlots.forItem(source);
        DrygmyItemSlots to = DrygmyItemSlots.forItem(output);
        return from == null || to == null ? null : to.remap(from, contents);
    }
}