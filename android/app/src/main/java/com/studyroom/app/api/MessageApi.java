package com.studyroom.app.api;

import com.studyroom.app.data.MessageItem;

import org.json.JSONObject;

import java.util.List;

/** 站内消息 REST 接口：列表、未读数、单条/全部已读。 */
public final class MessageApi {

    private MessageApi() {}

    /** 拉取当前用户全部站内消息。 */
    public static List<MessageItem> listMessages(String token) throws Exception {
        JSONObject res = ApiClient.get("/messages", token);
        return ApiMappers.parseMessages(res.optJSONArray("items"));
    }

    /** 未读消息条数。 */
    public static long unreadCount(String token) throws Exception {
        JSONObject res = ApiClient.get("/messages/unread-count", token);
        return res.optLong("count", 0);
    }

    /** 将单条消息标记为已读。 */
    public static void markRead(String token, long messageId) throws Exception {
        ApiClient.post("/messages/" + messageId + "/read", new JSONObject(), token);
    }

    /** 将单条消息标记为未读。 */
    public static void markUnread(String token, long messageId) throws Exception {
        ApiClient.post("/messages/" + messageId + "/unread", new JSONObject(), token);
    }

    /** 全部标记已读，返回更新条数。 */
    public static int markAllRead(String token) throws Exception {
        JSONObject res = ApiClient.post("/messages/read-all", new JSONObject(), token);
        return res.optInt("count", 0);
    }
}
