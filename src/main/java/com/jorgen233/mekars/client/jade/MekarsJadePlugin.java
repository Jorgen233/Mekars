package com.jorgen233.mekars.client.jade;

import com.jorgen233.mekars.relay.MekarsRelayBlock;
import com.jorgen233.mekars.sourcejar.MekarsSourceJarBlock;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/**
 * Jade 联动入口：注册四档魔源罐与五类魔源中转器的面板。
 *
 * <p>Jade 是可选的客户端模组，本类只在 Jade 存在时由 Jade 的插件扫描加载；
 * 未安装 Jade 时不会触达任何 Jade 类型。</p>
 */
@WailaPlugin
public class MekarsJadePlugin implements IWailaPlugin {

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(SourceJarProgressProvider.INSTANCE, MekarsSourceJarBlock.class);
        registration.registerBlockComponent(RelayProgressProvider.INSTANCE, MekarsRelayBlock.class);
    }
}