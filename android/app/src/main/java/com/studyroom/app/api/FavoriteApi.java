package com.studyroom.app.api;

import org.json.JSONObject;

import java.util.List;

/** 收藏自习室 REST 接口。 */
public final class FavoriteApi {

    private FavoriteApi() {}

    /** 当前用户收藏的自习室 id 列表。 */
    public static List<Integer> listFavorites(String token) throws Exception {
        JSONObject res = ApiClient.get("/favorites", token);
        return ApiMappers.parseFavoriteIds(res.optJSONArray("items"));
    }

    /** 切换收藏并返回最新收藏 id 列表。 */
    public static List<Integer> toggleFavorite(String token, int roomId) throws Exception {
        JSONObject res = ApiClient.post("/favorites/" + roomId, new JSONObject(), token);
        return ApiMappers.parseFavoriteIds(res.optJSONArray("items"));
    }

    /** 清空当前用户全部收藏。 */
    public static void clearFavorites(String token) throws Exception {
        ApiClient.delete("/favorites", token);
    }
}
