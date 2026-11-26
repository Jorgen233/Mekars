package com.jorgen233.mekars.client.jade;

import com.hollingsworth.arsnouveau.api.source.AbstractSourceMachine;
import com.jorgen233.mekars.MekArsMod;
import com.jorgen233.mekars.relay.IRelayTile;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/**
 * Jade 面板里的中转器信息。
 *
 * <p>排版与魔源罐一致：复用 {@link SourceJarBarElement}（100×15、1 像素纯黑边框、
 * 纯白文字、按比例平铺 Ars 的 {@code mana_still}），条内文字是 {@code 当前量 / 总容量}。
 * 条下再补一行「传输速率 X/s」——中转器之间唯一的差别就是每秒传输量，而按需求不在物品
 * tooltip / 准心里写数值，所以这行是它唯一的展示位置。标签里不带任何标点：中文用全角、
 * 英文用半角都不需要，避免某一语言下出现另一种语言的冒号。</p>
 *
 * <p>分流型 / 折跃型没有「跨 tick 的存量」（Ars 在同一个 tick 内抽完即推），画条只会永远显示 0，
 * 所以这两类只显示速率行，魔源条由 {@code RelayKind#hasPersistentBuffer()} 决定是否出现。</p>
 *
 * <p>客户端插件：中转器的存储变化会触发方块实体更新包（见 {@code MekarsRelayTile}），
 * 因此这里直接读客户端方块实体即可，不需要服务端数据包。</p>
 */
public enum RelayProgressProvider implements IBlockComponentProvider {

    INSTANCE;

    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(MekArsMod.MODID, "source_relay");

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        if (!(accessor.getBlockEntity() instanceof AbstractSourceMachine machine)
                || !(accessor.getBlockEntity() instanceof IRelayTile relay)) {
            return;
        }
        // 分流型 / 折跃型是 Ars 的直通结构（同 tick 抽完即推），画条只会一直显示 0，所以只留速率
        if (relay.kind().showsBufferBar()) {
            int capacity = Math.max(1, machine.getMaxSource());
            int amount = Math.min(Math.max(0, machine.getSource()), capacity);
            Component text = Component.literal(
                    JadeSourceText.format(amount) + " / " + JadeSourceText.format(capacity));
            tooltip.add(new SourceJarBarElement(text, (float) amount / capacity));
        }
        tooltip.add(Component.translatable("mekars.jade.relay.transfer",
                JadeSourceText.format(relay.kind().value(relay.tier()))));
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }

    @Override
    public int getDefaultPriority() {
        return 1000;
    }
}