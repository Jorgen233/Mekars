package com.jorgen233.mekars.client.jade;

import com.jorgen233.mekars.MekArsMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/**
 * 灌注机 / 灌注工厂、提炼机 / 提炼工厂、附魔室 / 附魔工厂、德格米模拟仓 / 德格米模拟工厂，
 * 以及魔源发电机的 Jade 面板。
 *
 * <p>每条面板先画与魔源罐同款的魔源条（{@code 当前 / 上限 魔源}，k / M / G 缩写）；随后按服务端数据
 * 追加机器自己的行：灌注机是「当前配方：产物名」，附魔工厂是「有效配方数量」。单方块附魔室
 * 不加数量行——它只有一个单元，数字恒为 0 或 1；德格米机器没有配方行，只显示魔源条。</p>
 *
 * <p>优先级取 {@link #PRIORITY}：Jade 里**数值小的先执行**。Mek 自己的 FE 行是默认优先级 0，
 * Jade 的物品列表是 1000，所以取 500 正好落在这两者之间——面板顺序是「电力 → 魔源 → 当前配方
 * / 有效配方数量」，物品列表排在后面。</p>
 *
 * <p>魔源等数据不随方块实体更新包同步，统一由 {@link SourceMachineServerData} 打包；
 * 本类只读 {@link BlockAccessor#getServerData()}，不直接读方块实体。</p>
 */
public enum SourceMachineProgressProvider implements IBlockComponentProvider {

    INSTANCE;

    private static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "source_machine");

    /** Mek 的 FE 行是 0、Jade 的物品列表是 1000：取中间值，保证三行按「电力 → 魔源 → 附加行」排。 */
    private static final int PRIORITY = 500;

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        // 只认灌注 / 提炼 / 附魔 / 德格米四类机器与魔源发电机：登记挂在 MekarsMachineBlock 上，其它机器一个字都不碰
        if (!SourceMachineServerData.supports(accessor.getBlockEntity())) {
            return;
        }
        CompoundTag data = accessor.getServerData();
        if (!data.contains(SourceMachineServerData.SOURCE)) {
            // 服务端还没回包（刚对准方块的第一帧）
            return;
        }

        tooltip.add(SourceJarBarElement.of(
                data.getInt(SourceMachineServerData.SOURCE),
                data.getInt(SourceMachineServerData.CAPACITY),
                accessor.showDetails()));

        if (data.contains(SourceMachineServerData.RECIPE_OUTPUT)) {
            ItemStack output = ItemStack.parseOptional(
                    accessor.getLevel().registryAccess(),
                    data.getCompound(SourceMachineServerData.RECIPE_OUTPUT));
            if (!output.isEmpty()) {
                tooltip.add(Component.translatable("mekars.jade.imbuement.recipe", output.getHoverName()));
            }
        }

        if (data.getInt(SourceMachineServerData.UNITS) > 1) {
            tooltip.add(Component.translatable("mekars.jade.enchanting.recipes",
                    data.getInt(SourceMachineServerData.RECIPES)));
        }
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }

    @Override
    public int getDefaultPriority() {
        return PRIORITY;
    }
}
