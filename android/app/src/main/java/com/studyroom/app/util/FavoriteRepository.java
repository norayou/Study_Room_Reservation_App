package com.studyroom.app.util;

import android.content.Context;

import com.studyroom.app.api.FavoriteApi;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 收藏自习室 ID 的内存缓存，与 {@link com.studyroom.app.api.FavoriteApi} 同步。
 */
public final class FavoriteRepository {
    private static FavoriteRepository instance;
    private final Set<Integer> favoriteIds = new LinkedHashSet<>();

    private FavoriteRepository() {}

    /** 在 Application 中初始化收藏 id 缓存单例。 */
    public static void init(Context context) {
        if (instance == null) {
            instance = new FavoriteRepository();
        }
    }

    /** 获取全局收藏缓存单例。 */
    public static FavoriteRepository get() {
        return instance;
    }

    /** 用服务端返回的 id 列表覆盖本地缓存。 */
    public synchronized void setFavoriteIds(List<Integer> ids) {
        favoriteIds.clear();
        if (ids != null) {
            favoriteIds.addAll(ids);
        }
    }

    /** 从服务端拉取收藏列表并更新本地缓存。 */
    public synchronized void refreshFromApi(String token) throws Exception {
        setFavoriteIds(FavoriteApi.listFavorites(token));
    }

    /** 判断指定自习室是否已收藏（读本地缓存）。 */
    public synchronized boolean isFavorite(int roomId) {
        return favoriteIds.contains(roomId);
    }

    /** 切换收藏状态，返回切换后是否为收藏。 */
    public synchronized boolean toggle(String token, int roomId) throws Exception {
        List<Integer> ids = FavoriteApi.toggleFavorite(token, roomId);
        setFavoriteIds(ids);
        return favoriteIds.contains(roomId);
    }

    /** 返回当前收藏 id 快照（不可变列表语义由调用方保证）。 */
    public synchronized List<Integer> getFavoriteIds() {
        return new ArrayList<>(favoriteIds);
    }

    /** 仅清空内存，不请求服务端（登出时配合 DataSync 使用）。 */
    public synchronized void clearLocal() {
        favoriteIds.clear();
    }

    /** 清空服务端与本地收藏。 */
    public synchronized void clearRemote(String token) throws Exception {
        FavoriteApi.clearFavorites(token);
        favoriteIds.clear();
    }
}
