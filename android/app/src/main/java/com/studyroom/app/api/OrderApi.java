package com.studyroom.app.api;

import com.studyroom.app.data.Order;
import com.studyroom.app.util.TimeSlotUtils;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 订单 REST 接口：列表、创建、签到、取消、延长、释放。 */
public final class OrderApi {

    private OrderApi() {}

    /** 查询当前用户订单，status 为空时返回全部。 */
    public static List<Order> listOrders(String token, String status) throws Exception {
        Map<String, String> q = new HashMap<>();
        if (status != null && !status.isEmpty()) {
            q.put("status", status);
        }
        JSONObject res = ApiClient.get("/orders", token, q.isEmpty() ? null : q);
        return ApiMappers.parseOrders(res.optJSONArray("items"));
    }

    /** 创建 pending 订单。 */
    public static Order createOrder(String token, int roomId, int seatNumber,
                                    String date, String timeSlot) throws Exception {
        JSONObject body = new JSONObject();
        body.put("roomId", roomId);
        body.put("seatNumber", seatNumber);
        body.put("date", date);
        body.put("timeSlot", timeSlot);
        JSONObject res = ApiClient.post("/orders", body, token);
        return ApiMappers.parseOrder(res);
    }

    /** 待签到订单签到，成功后状态变为 ongoing。 */
    public static Order checkIn(String token, int orderId) throws Exception {
        JSONObject res = ApiClient.post("/orders/" + orderId + "/check-in", new JSONObject(), token);
        return ApiMappers.parseOrder(res);
    }

    /** 取消 pending 订单。 */
    public static Order cancel(String token, int orderId) throws Exception {
        JSONObject res = ApiClient.post("/orders/" + orderId + "/cancel", new JSONObject(), token);
        return ApiMappers.parseOrder(res);
    }

    /** 查询服务端是否允许延长当前时段。 */
    public static boolean canExtend(String token, int orderId) throws Exception {
        JSONObject res = ApiClient.get("/orders/" + orderId + "/can-extend", token);
        return res.optBoolean("canExtend", false);
    }

    /** 延长 ongoing 订单时段，返回新时段与增加的小时数。 */
    public static TimeSlotUtils.ExtendResult extend(String token, int orderId, String language)
            throws Exception {
        Map<String, String> q = new HashMap<>();
        q.put("language", language);
        JSONObject res = ApiClient.post(
                "/orders/" + orderId + "/extend?language=" + language,
                new JSONObject(),
                token);
        return new TimeSlotUtils.ExtendResult(
                res.getString("newTimeSlot"),
                res.optInt("addedHours", 0),
                res.optInt("addedPeriods", 0)
        );
    }

    /** 释放座位，订单变为 completed。 */
    public static Order release(String token, int orderId, String language) throws Exception {
        JSONObject res = ApiClient.post(
                "/orders/" + orderId + "/release?language=" + language,
                new JSONObject(),
                token);
        return ApiMappers.parseOrder(res);
    }
}
