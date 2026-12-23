package com.jorgen233.mekars.machine.config;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * 让机器把配置卡里的本模组自有配置接入 {@link MekarsConfigData}。
 *
 * <p>机器只覆写自己关心的 {@link #writeMekarsConfig} / {@link #applyMekarsConfig}；
 * Mek 的侧配置、弹出、红石、频率等仍由 {@code super.getConfigurationData} /
 * {@code super.setConfigurationData} 负责。不同继承层次的机器都通过同一组默认方法读写配置卡，
 * 数据格式和旧卡兼容逻辑集中在 {@link MekarsConfigData}。</p>
 */
public interface MekarsConfigurable {

    /** 取卡：把机器当前的本模组配置写进数据快照。 */
    default void writeMekarsConfig(MekarsConfigData data, Player player) {
    }

    /** 用卡：应用数据快照中本机器关心的配置；旧卡缺少字段时不要改动对应状态。 */
    default void applyMekarsConfig(MekarsConfigData data, @Nullable ServerPlayer player) {
    }

    /** 在 Mek 生成的数据标签上追加本模组配置，返回同一个标签。 */
    default CompoundTag writeMekarsConfigCard(CompoundTag mekData, Player player) {
        MekarsConfigData data = new MekarsConfigData();
        writeMekarsConfig(data, player);
        data.writeTo(mekData);
        return mekData;
    }

    /** 从配置卡数据中读取并应用本模组配置。 */
    default void applyMekarsConfigCard(CompoundTag cardData, Player player) {
        applyMekarsConfig(MekarsConfigData.read(cardData),
                player instanceof ServerPlayer serverPlayer ? serverPlayer : null);
    }
}
