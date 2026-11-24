package com.jorgen233.mekars.machine;

/**
 * 本模组的「吃魔源的机器」。
 *
 * <p>只暴露界面与同步需要的两个读数；魔源的进入方式统一是「界面里的魔源槽」与「Ars 的魔源能力」
 * （支配之杖、中继器、ArsEng 的 ME 源导出），没有手持物品直接注入这条路。</p>
 */
public interface ISourceMachine {

    /** 当前魔源缓存。 */
    int getSource();

    /** 魔源缓存上限（至少为 1）。 */
    int getSourceCapacity();
}