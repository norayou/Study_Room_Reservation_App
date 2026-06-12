package com.studyroom.app.util;

import android.util.Log;

import com.studyroom.app.data.MessageItem;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 消息通知本地化。
 * <p>
 * 简体中文直接展示后端返回的 title/content；繁体/英文优先读 {@code eventKey}/{@code payload}，
 * 若数据库中仍是旧版纯中文内容，则通过 {@link #parseLegacyContent} 中的正则提取字段后再走 i18n 模板。
 * 静态块内的中文标题/时间标签为 API 兼容映射，不是界面硬编码文案。
 */
public final class MessageMapper {
    private static final String TAG = "MessageMapper";

    private MessageMapper() {}

    /** 适配器层使用的本地化结果（标题、正文、相对时间）。 */
    public static final class DisplayText {
        public final String title;
        public final String content;
        public final String time;

        /** @param time 已本地化的相对时间文案。 */
        DisplayText(String title, String content, String time) {
            this.title = title;
            this.content = content;
            this.time = time;
        }
    }

    private static final Map<String, String> TITLE_TO_EVENT = new HashMap<>();
    private static final Map<String, String> TIME_LABELS = new HashMap<>();

    /** 旧消息仅有中文 title 时，反查 eventKey 以便套用 msg.* 模板。 */
    static {
        TITLE_TO_EVENT.put("预约成功", "booking_created");
        TITLE_TO_EVENT.put("签到成功", "check_in");
        TITLE_TO_EVENT.put("预约取消", "booking_cancelled");
        TITLE_TO_EVENT.put("学习完成", "study_completed");
        TITLE_TO_EVENT.put("时段延长", "extended");
        TITLE_TO_EVENT.put("即将签到", "check_in_reminder");
        TITLE_TO_EVENT.put("预约过期", "expired");
        TITLE_TO_EVENT.put("预约受限", "violation_ban");
        TITLE_TO_EVENT.put("未及时释放座位", "no_release");

        TIME_LABELS.put("刚刚", "msg.time.justNow");
        TIME_LABELS.put("剛剛", "msg.time.justNow");
        TIME_LABELS.put("2分钟前", "msg.time.minutesAgo2");
        TIME_LABELS.put("10分钟前", "msg.time.minutesAgo10");
        TIME_LABELS.put("1小时前", "msg.time.hoursAgo1");
        TIME_LABELS.put("昨天", "msg.time.yesterday");
    }

    /** 将单条消息转为当前语言下的展示文案。 */
    public static DisplayText localize(MessageItem item) {
        if (item == null) {
            return new DisplayText("", "", "");
        }
        if (AppSettingsManager.get().preferApiTextContent()) {
            return new DisplayText(item.title, item.content, item.time);
        }

        String eventKey = normalizeKey(item.eventKey);
        if (eventKey == null) {
            eventKey = TITLE_TO_EVENT.get(item.title);
        }
        JSONObject payload = parsePayload(item.payload);
        if (payload.length() == 0) {
            payload = parseLegacyContent(eventKey, item.content);
        }

        if (eventKey != null) {
            DisplayText localized = localizeEvent(eventKey, payload);
            if (localized != null) {
                return new DisplayText(
                        localized.title,
                        localized.content,
                        localizeTime(item.time));
            }
        }
        return new DisplayText(item.title, item.content, localizeTime(item.time));
    }

    /** 解析消息 payload JSON，失败时返回空对象。 */
    private static JSONObject parsePayload(String raw) {
        if (raw == null || raw.trim().isEmpty() || "null".equalsIgnoreCase(raw.trim())) {
            return new JSONObject();
        }
        try {
            return new JSONObject(raw);
        } catch (Exception e) {
            Log.w(TAG, "Failed to parse message payload JSON", e);
            return new JSONObject();
        }
    }

    /** 按 eventKey 与 payload 生成本地化标题与正文。 */
    private static DisplayText localizeEvent(String eventKey, JSONObject payload) {
        String prefix = eventPrefix(eventKey, payload);
        if (prefix == null) {
            return null;
        }
        String title = t("msg." + prefix + ".title");
        String content = buildContent(prefix, payload);
        return new DisplayText(title, content, null);
    }

    /** 根据事件类型前缀选择 msg.* 模板并填充 payload 字段。 */
    private static String buildContent(String prefix, JSONObject payload) {
        switch (prefix) {
            case "bookingCreated":
                return String.format(Locale.US, t("msg.bookingCreated.content"),
                        roomName(payload), seatLabel(payload.optInt("seatNumber", 0)),
                        payload.optString("date", ""), payload.optString("timeSlot", ""));
            case "checkIn":
                return String.format(Locale.US, t("msg.checkIn.content"),
                        roomName(payload), seatLabel(payload.optInt("seatNumber", 0)));
            case "bookingCancelled":
                return String.format(Locale.US, t("msg.bookingCancelled.content"),
                        cancelReason(payload.optString("reasonKey", "user")),
                        roomName(payload), seatLabel(payload.optInt("seatNumber", 0)),
                        payload.optString("date", ""), payload.optString("timeSlot", ""));
            case "studyCompleted":
                return String.format(Locale.US, t("msg.studyCompleted.content"),
                        localizeDuration(payload.optString("duration", "")));
            case "extended":
                return String.format(Locale.US, t("msg.extended.content"),
                        roomName(payload), payload.optString("timeSlot", ""));
            case "checkInReminder":
                return String.format(Locale.US, t("msg.checkInReminder.content"),
                        roomName(payload), payload.optInt("minutesLeft", 0));
            case "checkInStart":
                return String.format(Locale.US, t("msg.checkInStart.content"), roomName(payload));
            case "checkInDeadlineReminder":
                return String.format(Locale.US, t("msg.checkInDeadlineReminder.content"),
                        roomName(payload), payload.optInt("minutesLeft", 0));
            case "violationBan":
                return String.format(Locale.US, t("msg.violationBan.content"),
                        payload.optString("banUntil", ""));
            case "expired":
                return String.format(Locale.US, t("msg.expired.content"),
                        roomName(payload), seatLabel(payload.optInt("seatNumber", 0)));
            case "noRelease":
                return String.format(Locale.US, t("msg.noRelease.content"),
                        roomName(payload), seatLabel(payload.optInt("seatNumber", 0)));
            default:
                return null;
        }
    }

    /**
     * 从旧版中文 content 中用正则提取 roomId/seatNumber/date 等，供 i18n 模板格式化。
     * 后端通知已写入 payload 时不会走到此方法。
     */
    private static JSONObject parseLegacyContent(String eventKey, String content) {
        JSONObject payload = new JSONObject();
        if (eventKey == null || content == null) {
            return payload;
        }
        try {
            switch (eventKey) {
                case "booking_created": {
                    Matcher m = Pattern.compile(
                            "您已成功预约(.+?) (\\d+)号座位，预约时间：(\\d{4}-\\d{2}-\\d{2}) (\\d{2}:\\d{2}-\\d{2}:\\d{2})"
                    ).matcher(content);
                    if (m.find()) {
                        putRoom(payload, m.group(1));
                        payload.put("seatNumber", Integer.parseInt(m.group(2)));
                        payload.put("date", m.group(3));
                        payload.put("timeSlot", m.group(4));
                    }
                    break;
                }
                case "check_in": {
                    Matcher m = Pattern.compile("您已成功签到(.+?) (\\d+)号座位").matcher(content);
                    if (m.find()) {
                        putRoom(payload, m.group(1));
                        payload.put("seatNumber", Integer.parseInt(m.group(2)));
                    }
                    break;
                }
                case "booking_cancelled": {
                    Matcher m = Pattern.compile(
                            "(.+?)：(.+?) (\\d+)号座位，(\\d{4}-\\d{2}-\\d{2}) (\\d{2}:\\d{2}-\\d{2}:\\d{2})"
                    ).matcher(content);
                    if (m.find()) {
                        payload.put("reasonKey", resolveLegacyReasonKey(m.group(1)));
                        putRoom(payload, m.group(2));
                        payload.put("seatNumber", Integer.parseInt(m.group(3)));
                        payload.put("date", m.group(4));
                        payload.put("timeSlot", m.group(5));
                    }
                    break;
                }
                case "study_completed": {
                    Matcher m = Pattern.compile("您已完成本次学习，(.+?)，继续加油！").matcher(content);
                    if (m.find()) {
                        payload.put("duration", m.group(1));
                    }
                    break;
                }
                case "extended": {
                    Matcher m = Pattern.compile("您预约的(.+?)座位已延长至 (\\d{2}:\\d{2}-\\d{2}:\\d{2})").matcher(content);
                    if (m.find()) {
                        putRoom(payload, m.group(1));
                        payload.put("timeSlot", m.group(2));
                    }
                    break;
                }
                case "check_in_reminder": {
                    Matcher m = Pattern.compile("您预约的(.+?)座位将在(\\d+)分钟后开始").matcher(content);
                    if (m.find()) {
                        putRoom(payload, m.group(1));
                        payload.put("minutesLeft", Integer.parseInt(m.group(2)));
                    }
                    break;
                }
                case "expired": {
                    Matcher m = Pattern.compile("您预约的(.+?) (\\d+)号座位未在规定时间内签到").matcher(content);
                    if (m.find()) {
                        putRoom(payload, m.group(1));
                        payload.put("seatNumber", Integer.parseInt(m.group(2)));
                    }
                    break;
                }
                default:
                    break;
            }
        } catch (Exception e) {
            Log.w(TAG, "Failed to parse legacy message content", e);
        }
        return payload;
    }

    /** 根据中文自习室名反查 roomId 写入 payload。 */
    private static void putRoom(JSONObject payload, String chineseRoomName) {
        int roomId = resolveRoomId(chineseRoomName.trim());
        if (roomId > 0) {
            try {
                payload.put("roomId", roomId);
            } catch (Exception e) {
                Log.w(TAG, "Failed to put roomId into message payload", e);
            }
        }
    }

    /** 将简体自习室名称匹配为 1–5 的 roomId。 */
    private static int resolveRoomId(String chineseRoomName) {
        for (int id = 1; id <= 5; id++) {
            String name = I18nManager.translateFromMap("zh-CN", "data.room." + id + ".name");
            if (chineseRoomName.equals(name)) {
                return id;
            }
        }
        return 0;
    }

    /** 旧版取消原因中文文案 → reasonKey。 */
    private static String resolveLegacyReasonKey(String reason) {
        if ("管理员已取消您的预约".equals(reason)) {
            return "admin";
        }
        return "user";
    }

    /** 从 payload.roomId 取当前语言的自习室名。 */
    private static String roomName(JSONObject payload) {
        int roomId = payload.optInt("roomId", 0);
        if (roomId > 0) {
            return RoomMapper.roomName(roomId);
        }
        return "";
    }

    /** 格式化「N 号座位」展示文案。 */
    private static String seatLabel(int seatNumber) {
        if (seatNumber <= 0) {
            return "";
        }
        return String.format(Locale.US, t("msg.seatLabel"), seatNumber);
    }

    /** 将 reasonKey 映射为取消原因说明。 */
    private static String cancelReason(String reasonKey) {
        if ("admin".equals(reasonKey)) {
            return t("msg.cancelReason.admin");
        }
        return t("msg.cancelReason.user");
    }

    /** 学习时长字段多语言兜底（含「本次学习」「0分钟」）。 */
    private static String localizeDuration(String duration) {
        if (duration == null || duration.isEmpty()) {
            return t("msg.duration.default");
        }
        if ("本次学习".equals(duration)) {
            return t("msg.duration.default");
        }
        if ("0分钟".equals(duration) || "0 min".equals(duration) || "0分鐘".equals(duration)) {
            return t("msg.duration.zero");
        }
        return duration;
    }

    /** 将后端相对时间标签（如「刚刚」）映射为当前语言。 */
    private static String localizeTime(String time) {
        if (time == null) {
            return "";
        }
        String key = TIME_LABELS.get(time.trim());
        return key != null ? t(key) : time;
    }

    /** 将 snake_case eventKey 转为 msg 模板前缀（如 bookingCreated）。 */
    private static String eventPrefix(String eventKey, JSONObject payload) {
        if ("check_in_reminder".equals(eventKey) && payload != null) {
            String kind = payload.optString("reminderKind", "");
            if ("deadline10".equals(kind)) {
                return "checkInDeadlineReminder";
            }
            if ("atStart".equals(kind)) {
                return "checkInStart";
            }
        }
        switch (eventKey) {
            case "booking_created":
                return "bookingCreated";
            case "check_in":
                return "checkIn";
            case "booking_cancelled":
                return "bookingCancelled";
            case "study_completed":
                return "studyCompleted";
            case "extended":
                return "extended";
            case "check_in_reminder":
                return "checkInReminder";
            case "violation_ban":
                return "violationBan";
            case "expired":
                return "expired";
            case "no_release":
                return "noRelease";
            default:
                return null;
        }
    }

    /** 当前语言 i18n 快捷访问。 */
    private static String t(String key) {
        return AppSettingsManager.get().t(key);
    }

    /** 将空或字面量 "null" 的 key 规范为 null。 */
    private static String normalizeKey(String key) {
        if (key == null || key.isEmpty() || "null".equalsIgnoreCase(key)) {
            return null;
        }
        return key;
    }
}
