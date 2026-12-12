package com.jorgen233.mekars.machine.imbuement;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * 「按配方作业的灌注机器」对外暴露的配方选择状态。
 *
 * <p>单方块灌注机与灌注工厂都实现本接口，选择配方的页签、悬浮窗以及 Jade 服务端数据都依赖这里的读取方法，
 * 因此弹窗、配方格与选择包可以两处共用，互不依赖具体的方块实体类型。</p>
 *
 * <p>配方选择状态在服务端计算、由容器追踪器同步到客户端；{@link #getSelectedRecipe()} 返回的是服务端
 * 运行时快照，不走容器同步，只供服务端侧（Jade 数据包）使用：</p>
 * <ul>
 *   <li>{@link #getSelectedIndex()} 与 {@link #getCatalogGeneration()} 一起用于判定「选中位置还对得上当前配方列表」；</li>
 *   <li>{@link #getBlockPos()} 用于把选择结果发回正确的机器。</li>
 * </ul>
 */
public interface IImbuementRecipeHolder {

    /** 机器方块坐标（选择配方的数据包按它定位机器）。 */
    BlockPos getBlockPos();

    /** 选中配方在服务端排序列表中的下标；-1 = 未选择。 */
    int getSelectedIndex();

    /** 配方列表代际；与客户端列表代际不一致时界面不画产物图标。 */
    int getCatalogGeneration();

    /**
     * 当前选中配方的运行时快照（服务端解析，不随容器同步）。
     *
     * <p>未选择、配方 id 已失效、或 {@code /reload} 后本 tick 还没重新解析时返回 {@code null}；
     * Jade 拿它读产物显示名，不参与机器逻辑。</p>
     */
    @Nullable
    SelectedImbuement getSelectedRecipe();

    /**
     * 换配方（服务端）：先把基座物品退回玩家，再复位进度并按新配方重算基座数量。
     *
     * <p>{@code recipeId} 为 {@code null} 表示清除选择；id 不存在时保持原选择。</p>
     */
    void setSelectedRecipe(@Nullable ResourceLocation recipeId, @Nullable ServerPlayer player);

    // ------------------------------------------------------------------
    // 配置卡
    // ------------------------------------------------------------------

    /** 配置卡里的键：选中配方 id（空串 = 未选择）。 */
    String NBT_CONFIG_RECIPE = "SelectedRecipe";

    /** 选中配方 id 字符串（空串 = 未选择）。 */
    String getSelectedRecipeId();

    /**
     * 取卡（Shift+右键）：把选中配方写进配置卡的数据。
     *
     * <p>选中配方存在机器自己的字段里，Mek 的 {@code writeSustainedData} 不搬它，所以这里补一份；
     * 未选配方时写空串，应用后同样按配置覆盖目标机器。</p>
     */
    default void writeConfigCardData(CompoundTag data) {
        data.putString(NBT_CONFIG_RECIPE, getSelectedRecipeId());
    }

    /**
     * 用卡（右键）：按卡里的 id 换配方。
     *
     * <p>换配方走 {@link #setSelectedRecipe(ResourceLocation, ServerPlayer)}，基座物品与不再匹配的主输入
     * 按既有规则退回玩家背包；配方与当前相同时该方法早退，基座保持不动。</p>
     *
     * <p>卡里没有本键（本次改动前取的旧卡）时不动配方；空串表示「未选配方」，
     * 会清空目标机器的选择并退回基座。</p>
     */
    default void applyConfigCardData(CompoundTag data, @Nullable ServerPlayer player) {
        if (!data.contains(NBT_CONFIG_RECIPE, Tag.TAG_STRING)) {
            return;
        }
        String recipeId = data.getString(NBT_CONFIG_RECIPE);
        if (recipeId.isEmpty()) {
            setSelectedRecipe(null, player);
            return;
        }
        ResourceLocation id = ResourceLocation.tryParse(recipeId);
        if (id != null) {
            setSelectedRecipe(id, player);
        }
    }
}