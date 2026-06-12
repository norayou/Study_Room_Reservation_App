package com.studyroom.app.util;

import com.studyroom.app.data.StudyRoom;

import org.json.JSONObject;

/** 自习室 JSON 与 i18n 兜底字段映射，API 缺字段时使用本地多语言文案。 */
public final class RoomMapper {
    private RoomMapper() {}

    /** 快捷获取全局设置（用于 t()）。 */
    private static AppSettingsManager settings() {
        return AppSettingsManager.get();
    }

    /** 按当前语言取 i18n 文案。 */
    private static String t(String key) {
        return settings().t(key);
    }

    /** 生成 data.room.{id}.{field} 形式的 i18n 键。 */
    private static String roomKey(int roomId, String field) {
        return "data.room." + roomId + "." + field;
    }

    /** 简体中文是否优先使用 API 返回的中文文案字段。 */
    private static boolean preferApiTextFields() {
        return AppSettingsManager.get().preferApiTextContent();
    }

    /** 优先 API 字段，否则读 i18n 兜底。 */
    private static String fieldOrI18n(JSONObject json, int roomId, String apiField, String i18nField) {
        if (preferApiTextFields()) {
            if (json.has(apiField) && !json.isNull(apiField)) {
                String value = json.optString(apiField, "").trim();
                if (!value.isEmpty()) {
                    return value;
                }
            }
        }
        return t(roomKey(roomId, i18nField));
    }

    /** 按 roomId 拼接校区·楼栋·楼层（纯 i18n 兜底，无 API 字段时）。 */
    public static String formatRoomLocation(int roomId) {
        return t(roomKey(roomId, "location")) + " · "
                + t(roomKey(roomId, "building")) + " · "
                + t(roomKey(roomId, "floor"));
    }

    /** 优先 API locationLabel，否则拼接 location · building · floor。 */
    public static String formatRoomLocation(JSONObject json, int roomId) {
        if (preferApiTextFields()
                && json.has("locationLabel") && !json.isNull("locationLabel")) {
            String label = json.optString("locationLabel", "").trim();
            if (!label.isEmpty()) {
                return label;
            }
        }
        String location = fieldOrI18n(json, roomId, "location", "location");
        String building = fieldOrI18n(json, roomId, "building", "building");
        String floor = fieldOrI18n(json, roomId, "floor", "floor");
        return location + " · " + building + " · " + floor;
    }

    /** 自习室显示名称（i18n 兜底）。 */
    public static String roomName(int roomId) {
        return t(roomKey(roomId, "name"));
    }

    /** 优先 API name 字段，否则读 i18n。 */
    public static String roomName(JSONObject json, int roomId) {
        return fieldOrI18n(json, roomId, "name", "name");
    }

    /** 将 /rooms/{id} 或列表项 JSON 转为 {@link StudyRoom} 模型。 */
    public static StudyRoom fromJson(JSONObject json) throws Exception {
        int id = (int) json.getLong("id");
        int total = json.getInt("total");
        int available = json.optInt("available", total);
        String coverImageUrl = null;
        if (json.has("coverImageUrl") && !json.isNull("coverImageUrl")) {
            String value = json.optString("coverImageUrl", "").trim();
            if (!value.isEmpty()) {
                coverImageUrl = value;
            }
        }
        return new StudyRoom(
                id,
                roomName(json, id),
                fieldOrI18n(json, id, "building", "building"),
                fieldOrI18n(json, id, "floor", "floor"),
                fieldOrI18n(json, id, "location", "location"),
                available,
                total,
                json.optBoolean("hasSocket", false),
                json.optBoolean("isSilent", false),
                json.optBoolean("isOpen", true),
                json.optBoolean("hot", false),
                json.optInt("todayHeat", 0),
                json.optString("openTime", "08:00 - 22:00"),
                fieldOrI18n(json, id, "description", "desc"),
                coverImageUrl
        );
    }
}
