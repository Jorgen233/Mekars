package com.jorgen233.mekars.client.jade;

import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.machine.enchanting.SourceEnchantingRoomTile;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/**
 * 附魔室 / 附魔工厂的 Jade 面板。
 *
 * <p>只加两行：与魔源罐同款的魔源条（紫条 + {@code 当前 / 上限}），以及工厂的「有效配方数量」
 * （已匹配到配方的单元数）。单方块附魔室不加后者——它只有一个单元，数字恒为 0 或 1。</p>
 *
 * <p>优先级取 {@link #PRIORITY}：Jade 里**数值小的先执行**。Mek 自己的 FE 行是默认优先级 0，
 * Jade 的物品列表是 1000，所以取 500 正好落在这两者之间——面板顺序是「电力 → 魔源 → 有效配方数量」，
 * 物品列表排在后面。</p>
 */
public enum SourceEnchantingProgressProvider implements IBlockComponentProvider {

    INSTANCE;

    private static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "source_enchanting_progress");

    /** Mek 的 FE 行是 0、Jade 的物品列表是 1000：取中间值，保证三行按「电力 → 魔源 → 数量」排。 */
    private static final int PRIORITY = 500;

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        // 只认附魔类机器的方块实体：登记挂在 MekarsMachineBlock 上，其它机器一个字都不碰
        if (!(accessor.getBlockEntity() instanceof SourceEnchantingRoomTile)) {
            return;
        }
        CompoundTag data = accessor.getServerData();
        if (!data.contains(SourceEnchantingServerData.SOURCE)) {
            // 服务端还没回包（刚对准方块的第一帧）
            return;
        }

        int capacity = Math.max(1, data.getInt(SourceEnchantingServerData.CAPACITY));
        int amount = Math.min(Math.max(0, data.getInt(SourceEnchantingServerData.SOURCE)), capacity);
        tooltip.add(new SourceJarBarElement(
                Component.literal(JadeSourceText.format(amount) + " / " + JadeSourceText.format(capacity)),
                (float) amount / capacity));

        if (data.getInt(SourceEnchantingServerData.UNITS) > 1) {
            tooltip.add(Component.translatable("mekars.jade.enchanting.recipes",
                    data.getInt(SourceEnchantingServerData.RECIPES)));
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