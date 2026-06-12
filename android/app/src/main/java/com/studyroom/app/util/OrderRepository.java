package com.studyroom.app.util;

import android.content.Context;

import com.studyroom.app.api.OrderApi;
import com.studyroom.app.data.Order;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 订单内存仓库：缓存服务端订单列表，封装预约/签到/取消/延长/释放等 API 调用。
 * 线程内使用 synchronized 保证列表读写一致。
 */
public class OrderRepository {
    private static OrderRepository instance;
    private final List<Order> orders = new ArrayList<>();
    /** 本机签到瞬间（毫秒），用于计时器精确到秒；服务端返回 HH:mm:ss 后可不再依赖。 */
    private final Map<Integer, Long> checkInEpochMs = new HashMap<>();

    private OrderRepository() {}

    /** 在 Application 中初始化单例（context 参数保留以与其他 Repository 一致）。 */
    public static void init(Context context) {
        if (instance == null) {
            instance = new OrderRepository();
        }
    }

    /** 获取全局订单缓存单例。 */
    public static OrderRepository get() {
        return instance;
    }

    /** 返回订单列表副本，避免外部直接修改内部缓存。 */
    public synchronized List<Order> getOrders() {
        return new ArrayList<>(orders);
    }

    /** 用新列表整体替换内存中的订单缓存。 */
    public synchronized void setOrders(List<Order> list) {
        orders.clear();
        if (list != null) {
            orders.addAll(list);
        }
    }

    /** 从服务端拉取全量订单并覆盖本地缓存。 */
    public synchronized void refreshFromApi(String token) throws Exception {
        setOrders(OrderApi.listOrders(token, null));
        for (Order o : orders) {
            if (o.checkInTime != null && o.checkInTime.split(":").length >= 3) {
                checkInEpochMs.remove(o.id);
            }
        }
    }

    /** 语言切换后刷新列表中的 roomName/location 展示。 */
    public synchronized void refreshLocalizedNames() {
        for (Order o : orders) {
            o.roomName = RoomMapper.roomName(o.roomId);
            o.location = RoomMapper.formatRoomLocation(o.roomId);
        }
    }

    /** 按订单 id 在本地缓存中查找，未找到返回 null。 */
    public synchronized Order find(int id) {
        for (Order o : orders) {
            if (o.id == id) {
                return o;
            }
        }
        return null;
    }

    /** 新增或更新本地缓存中的单条订单（新订单插入列表头部）。 */
    public synchronized void upsert(Order order) {
        if (order == null) {
            return;
        }
        if ("completed".equals(order.status) || "cancelled".equals(order.status)) {
            checkInEpochMs.remove(order.id);
        }
        for (int i = 0; i < orders.size(); i++) {
            if (orders.get(i).id == order.id) {
                orders.set(i, order);
                return;
            }
        }
        orders.add(0, order);
    }

    /** 本机记录的签到时刻，优先用于进行中订单的实时计时。 */
    public synchronized Long getCheckInEpochMs(int orderId) {
        return checkInEpochMs.get(orderId);
    }

    /** 提交预约并写入本地缓存头部。 */
    public synchronized Order addOrder(String token, int roomId, int seatNumber,
                                      String date, String timeSlot) throws Exception {
        Order order = OrderApi.createOrder(token, roomId, seatNumber, date, timeSlot);
        upsert(order);
        return order;
    }

    /** 本地预判是否可签到，与按钮 enabled 状态一致；最终以服务端为准。 */
    public synchronized String getCheckInErrorKey(Order o) {
        return CheckInUtils.getCheckInErrorKey(o);
    }

    /** 签到：调用 API 并 upsert 返回的 ongoing 订单。 */
    public synchronized Order checkIn(String token, int orderId) throws Exception {
        long epochMs = AppClock.get().nowMs();
        Order order = OrderApi.checkIn(token, orderId);
        checkInEpochMs.put(order.id, epochMs);
        upsert(order);
        return order;
    }

    /** 取消 pending 预约。 */
    public synchronized Order cancel(String token, int orderId) throws Exception {
        Order order = OrderApi.cancel(token, orderId);
        upsert(order);
        return order;
    }

    /** 延长当前订单时段，成功后刷新全量列表以保持 seat 占用一致。 */
    public synchronized TimeSlotUtils.ExtendResult extend(String token, int orderId, String language)
            throws Exception {
        TimeSlotUtils.ExtendResult result = OrderApi.extend(token, orderId, language);
        refreshFromApi(token);
        return result;
    }

    /** 询问服务端是否仍可延长（22:00 前且符合续时规则）。 */
    public synchronized boolean canExtend(String token, int orderId) throws Exception {
        return OrderApi.canExtend(token, orderId);
    }

    /** 主动释放座位，订单变为 completed。 */
    public synchronized Order release(String token, int orderId, String language) throws Exception {
        Order order = OrderApi.release(token, orderId, language);
        upsert(order);
        return order;
    }

    /** 「再次预约」跳转选座页时使用的 roomId。 */
    public synchronized int getRoomIdForBookAgain(int orderId) {
        Order o = find(orderId);
        return o != null ? o.roomId : 1;
    }

    /** 登出时清空内存订单缓存。 */
    public synchronized void clear() {
        orders.clear();
    }
}
