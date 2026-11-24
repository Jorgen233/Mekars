package com.jorgen233.mekars.machine;

/**
 * 本模组的「吃魔源的机器」。
 *
 * <p>方块层只管这一件事：手持魔源宝石右键时把魔源塞进机器。机器自己决定要不要接受这种注入，
 * 所以接口里既有 {@link #addSourceFromGem(int)} 也有 {@link #acceptsSourceGemInjection()}——
 * 灌注机沿用右键注入，发电机只走界面槽位与中继器。</p>
 */
public interface ISourceMachine {

    /**
     * 一次性注入魔源（右键魔源宝石走这里）。
     *
     * @return 实际注入量，0 表示缓存已满或参数非法
     */
    int addSourceFromGem(int amount);

    /** 当前魔源缓存。 */
    int getSource();

    /** 魔源缓存上限（至少为 1）。 */
    int getSourceCapacity();

    /** 是否接受手持魔源宝石右键注入。 */
    default boolean acceptsSourceGemInjection() {
        return true;
    }
}