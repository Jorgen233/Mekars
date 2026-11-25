package com.jorgen233.mekars.relay;

/**
 * 本模组中转器方块实体的公共视图：让界面（Jade 面板）不必区分五种类别。
 */
public interface IRelayTile {

    /** 本方块实体属于哪一类中转器。 */
    RelayKind kind();

    /** 本方块实体属于哪一档。 */
    RelayTier tier();
}