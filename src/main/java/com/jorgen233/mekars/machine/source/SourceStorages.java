package com.jorgen233.mekars.machine.source;

import com.hollingsworth.arsnouveau.common.capability.SourceStorage;

/**
 * Ars {@link SourceStorage} 的创建辅助：统一在内容变化时同步方块实体。
 */
public final class SourceStorages {

    private SourceStorages() {
    }

    /** 魔源罐用的两参数存储：容量与传输上限同值。 */
    public static SourceStorage create(int capacity, Runnable onChanged) {
        return new SourceStorage(capacity, capacity) {
            @Override
            public void onContentsChanged() {
                onChanged.run();
            }
        };
    }

    /** 中转器用的三参数存储：分别指定容量、单次接收与单次抽取上限。 */
    public static SourceStorage create(int capacity, int maxReceive, int maxExtract, Runnable onChanged) {
        return new SourceStorage(capacity, maxReceive, maxExtract) {
            @Override
            public void onContentsChanged() {
                onChanged.run();
            }
        };
    }
}
