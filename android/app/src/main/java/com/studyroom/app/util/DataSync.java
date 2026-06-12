package com.studyroom.app.util;

/** 登录后一次性拉取订单与收藏；登出时清空本地缓存。 */
public final class DataSync {
    private DataSync() {}

    /** 登录后或进入主页时拉取订单与收藏，写入内存仓库（缓存关闭时跳过）。 */
    public static void syncAll(String token) throws Exception {
        if (!AppSettingsManager.get().isCacheEnabled()) {
            return;
        }
        OrderRepository.get().refreshFromApi(token);
        FavoriteRepository.get().refreshFromApi(token);
    }

    /** 登出时清空本地订单与收藏缓存。 */
    public static void clearAll() {
        OrderRepository.get().clear();
        FavoriteRepository.get().clearLocal();
    }
}
