package com.studyroom.app.api;

import com.studyroom.app.data.Seat;
import com.studyroom.app.data.StudyRoom;
import com.studyroom.app.util.RoomMapper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 自习室与座位相关 REST 接口。 */
public final class RoomApi {

    private RoomApi() {}

    /** 自习室列表，可选 date/timeSlot 计算各室剩余座位。 */
    public static List<StudyRoom> listRooms(String token, String date, String timeSlot) throws Exception {
        Map<String, String> query = query(date, timeSlot);
        JSONObject res = ApiClient.get("/rooms", token, query.isEmpty() ? null : query);
        return ApiMappers.parseRooms(res.optJSONArray("items"));
    }

    /** 首页热门自习室（按 todayHeat 排序）。 */
    public static List<StudyRoom> listHotRooms(String token, String date, String timeSlot) throws Exception {
        Map<String, String> query = query(date, timeSlot);
        JSONObject res = ApiClient.get("/rooms/hot", token, query.isEmpty() ? null : query);
        return ApiMappers.parseRooms(res.optJSONArray("items"));
    }

    /** 单个自习室详情。 */
    public static StudyRoom getRoom(String token, int roomId, String date, String timeSlot) throws Exception {
        Map<String, String> query = query(date, timeSlot);
        JSONObject res = ApiClient.get("/rooms/" + roomId, token, query.isEmpty() ? null : query);
        return RoomMapper.fromJson(res);
    }

    /** 指定日期时段下的座位网格状态列表。 */
    public static List<Seat> getSeats(String token, int roomId, String date, String timeSlot) throws Exception {
        Map<String, String> q = new HashMap<>();
        q.put("date", date);
        q.put("timeSlot", timeSlot);
        JSONObject res = ApiClient.get("/rooms/" + roomId + "/seats", token, q);
        return ApiMappers.parseSeats(res.optJSONArray("items"));
    }

    /** 仅返回可用座位数量，用于详情页大数字展示。 */
    public static int getAvailableCount(String token, int roomId, String date, String timeSlot)
            throws Exception {
        Map<String, String> q = new HashMap<>();
        q.put("date", date);
        q.put("timeSlot", timeSlot);
        JSONObject res = ApiClient.get("/rooms/" + roomId + "/seats", token, q);
        return res.optInt("available", 0);
    }

    /** 组装可选的 date、timeSlot 查询参数。 */
    private static Map<String, String> query(String date, String timeSlot) {
        Map<String, String> q = new HashMap<>();
        if (date != null && !date.isEmpty()) {
            q.put("date", date);
        }
        if (timeSlot != null && !timeSlot.isEmpty()) {
            q.put("timeSlot", timeSlot);
        }
        return q;
    }
}
