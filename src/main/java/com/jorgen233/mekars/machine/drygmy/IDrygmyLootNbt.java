package com.jorgen233.mekars.machine.drygmy;

import net.minecraft.core.BlockPos;

/**
 * 「产出带 NBT 战利品」开关的宿主方块实体。
 *
 * <p>德格米模拟仓与四档模拟工厂共用同一套 NBT 开关页签与同一个 C→S 包，客户端与网络层只认这个接口，
 * 不关心背后是单方块还是工厂。</p>
 */
public interface IDrygmyLootNbt {

    /** 当前是否产出带 NBT 的战利品。 */
    boolean isLootNbtEnabled();

    /** 切换开关（服务端调用，界面只发包）。 */
    void setLootNbt(boolean value);

    /** 方块坐标（包路由校验用）。 */
    BlockPos getBlockPos();
}