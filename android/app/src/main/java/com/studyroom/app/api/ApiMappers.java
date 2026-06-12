package com.studyroom.app.api;

import com.studyroom.app.data.MessageItem;
import com.studyroom.app.data.Order;
import com.studyroom.app.data.Seat;
import com.studyroom.app.data.StudyRoom;
import com.studyroom.app.data.Violation;
import com.studyroom.app.util.RoomMapper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** 将后端 JSON 解析为 App 内数据模型（自习室、订单、消息等）。 */
public final class ApiMappers {
    private ApiMappers() {}

    /** JSON null / 缺失字段时 optString 可能得到 "null" 字符串，需归一化为 Java null。 */
    static String optNullableString(JSONObject json, String key) {
        if (json == null || !json.has(key) || json.isNull(key)) {
            return null;
        }
        String value = json.optString(key, "").trim();
        if (value.isEmpty() || "null".equalsIgnoreCase(value)) {
            return null;
        }
        return value;
    }

    /** 解析自习室 JSON 数组。 */
    public static List<StudyRoom> parseRooms(JSONArray items) throws Exception {
        List<StudyRoom> rooms = new ArrayList<>();
        if (items == null) {
            return rooms;
        }
        for (int i = 0; i < items.length(); i++) {
            rooms.add(RoomMapper.fromJson(items.getJSONObject(i)));
        }
        return rooms;
    }

    /** 解析订单 JSON 数组。 */
    public static List<Order> parseOrders(JSONArray items) throws Exception {
        List<Order> orders = new ArrayList<>();
        if (items == null) {
            return orders;
        }
        for (int i = 0; i < items.length(); i++) {
            orders.add(parseOrder(items.getJSONObject(i)));
        }
        return orders;
    }

    /** 解析单条订单 JSON。 */
    public static Order parseOrder(JSONObject json) throws Exception {
        int roomId = json.getInt("roomId");
        Order order = new Order(
                (int) json.getLong("id"),
                roomId,
                RoomMapper.roomName(json, roomId),
                RoomMapper.formatRoomLocation(json, roomId),
                json.getInt("seatNumber"),
                json.getString("date"),
                json.getString("timeSlot"),
                json.getString("status"),
                json.optString("checkInTime", null),
                json.optString("duration", null),
                json.optString("checkInDeadline", null)
        );
        if (json.has("extendNote") && !json.isNull("extendNote")) {
            order.extendNote = json.getString("extendNote");
        }
        if (json.has("canExtend") && !json.isNull("canExtend")) {
            order.canExtend = json.getBoolean("canExtend");
        }
        return order;
    }

    /** 解析座位网格 JSON 数组（available/occupied/unavailable）。 */
    public static List<Seat> parseSeats(JSONArray items) throws Exception {
        List<Seat> seats = new ArrayList<>();
        if (items == null) {
            return seats;
        }
        for (int i = 0; i < items.length(); i++) {
            JSONObject s = items.getJSONObject(i);
            seats.add(new Seat(
                    s.getInt("id"),
                    s.getString("status"),
                    s.getInt("row"),
                    s.getInt("col")
            ));
        }
        return seats;
    }

    /** 解析站内消息列表，含 eventKey/payload 供本地化。 */
    public static List<MessageItem> parseMessages(JSONArray items) throws Exception {
        List<MessageItem> list = new ArrayList<>();
        if (items == null) {
            return list;
        }
        for (int i = 0; i < items.length(); i++) {
            JSONObject m = items.getJSONObject(i);
            list.add(new MessageItem(
                    (int) m.getLong("id"),
                    m.getString("type"),
                    m.getString("title"),
                    m.getString("content"),
                    m.getString("time"),
                    optNullableString(m, "eventKey"),
                    optNullableString(m, "payload"),
                    m.optBoolean("isRead", false)
            ));
        }
        return list;
    }

    /** 解析违规记录列表，含 typeKey/payload 供本地化。 */
    public static List<Violation> parseViolations(JSONArray items) throws Exception {
        List<Violation> list = new ArrayList<>();
        if (items == null) {
            return list;
        }
        for (int i = 0; i < items.length(); i++) {
            JSONObject v = items.getJSONObject(i);
            list.add(new Violation(
                    (int) v.getLong("id"),
                    v.getString("type"),
                    v.getString("description"),
                    v.getString("date"),
                    v.getString("time"),
                    v.getString("penalty"),
                    v.getString("status"),
                    optNullableString(v, "typeKey"),
                    optNullableString(v, "payload")
            ));
        }
        return list;
    }

    /** 解析收藏自习室 id 列表。 */
    public static List<Integer> parseFavoriteIds(JSONArray items) throws Exception {
        List<Integer> ids = new ArrayList<>();
        if (items == null) {
            return ids;
        }
        for (int i = 0; i < items.length(); i++) {
            ids.add((int) items.getLong(i));
        }
        return ids;
    }
}
