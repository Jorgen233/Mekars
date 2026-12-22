package com.jorgen233.mekars.client.jade;

import com.jorgen233.mekars.block.MekarsMachineBlock;
import com.jorgen233.mekars.relay.MekarsRelayBlock;
import com.jorgen233.mekars.sourcejar.MekarsSourceJarBlock;
import com.jorgen233.mekars.sourcepipe.SourcePipeBlock;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/**
 * Jade 联动入口：注册四档魔源罐、五类魔源中转器、基础魔源管道，以及灌注 / 提炼 / 附魔 / 德格米四类机器（含工厂）与魔源发电机的面板。
 *
 * <p>机器类数据不随方块实体更新包同步，所以要同时登记服务端数据提供器（{@link IWailaCommonRegistration}）
 * 与客户端绘制（{@link IWailaClientRegistration}）；登记在 {@link MekarsMachineBlock} 上，
 * 由提供器自己按方块实体类型区分，其它机器不受影响。</p>
 *
 * <p>Jade 是可选的客户端模组，本类只在 Jade 存在时由 Jade 的插件扫描加载；
 * 未安装 Jade 时不会触达任何 Jade 类型。</p>
 */
@WailaPlugin
public class MekarsJadePlugin implements IWailaPlugin {

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(SourceMachineServerData.INSTANCE, MekarsMachineBlock.class);
        registration.registerBlockDataProvider(SourcePipeServerData.INSTANCE, SourcePipeBlock.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(SourceJarProgressProvider.INSTANCE, MekarsSourceJarBlock.class);
        registration.registerBlockComponent(RelayProgressProvider.INSTANCE, MekarsRelayBlock.class);
        registration.registerBlockComponent(SourcePipeProgressProvider.INSTANCE, SourcePipeBlock.class);
        registration.registerBlockComponent(SourceMachineProgressProvider.INSTANCE, MekarsMachineBlock.class);
    }
}
