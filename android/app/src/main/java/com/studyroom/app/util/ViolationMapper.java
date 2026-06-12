package com.studyroom.app.util;

import android.util.Log;

import com.studyroom.app.data.Violation;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 违规记录本地化。
 * <p>
 * 逻辑与 {@link MessageMapper} 类似：简体直接用 API 字段；其他语言读 typeKey/payload，
 * 旧数据则靠中文 type/description 反查。静态块中的中文 type 为后端历史数据兼容。
 */
public final class ViolationMapper {
    private static final String TAG = "ViolationMapper";

    private ViolationMapper() {}

    /** 列表项展示用的类型、描述与处罚说明。 */
    public static final class DisplayText {
        public final String type;
        public final String description;
        public final String penalty;

        /** 违规列表项展示用文案。 */
        DisplayText(String type, String description, String penalty) {
            this.type = type;
            this.description = description;
            this.penalty = penalty;
        }
    }

    private static final Map<String, String> TYPE_TO_KEY = new HashMap<>();

    /** 旧记录仅有中文 type 字段时，映射到 typeKey。 */
    static {
        TYPE_TO_KEY.put("未按时签到", "missed_check_in");
        TYPE_TO_KEY.put("恶意占座", "seat_hogging");
        TYPE_TO_KEY.put("未及时释放座位", "no_release");
    }

    /** 将单条违规记录转为当前语言下的展示文案。 */
    public static DisplayText localize(Violation violation) {
        if (violation == null) {
            return new DisplayText("", "", "");
        }
        if (AppSettingsManager.get().preferApiTextContent()) {
            return new DisplayText(violation.type, violation.description, violation.penalty);
        }

        String typeKey = normalizeKey(violation.typeKey);
        if (typeKey == null) {
            typeKey = TYPE_TO_KEY.get(violation.type);
        }

        JSONObject payload = parsePayload(violation.payload);
        if (payload.length() == 0 && typeKey != null) {
            payload = parseLegacyDescription(typeKey, violation.description);
        }

        if (typeKey != null) {
            return new DisplayText(
                    localizeType(typeKey),
                    localizeDescription(typeKey, payload, violation.description),
                    localizePenalty(violation.penalty));
        }
        return new DisplayText(violation.type, violation.description, localizePenalty(violation.penalty));
    }

    /** 解析违规 payload JSON。 */
    private static JSONObject parsePayload(String raw) {
        if (raw == null || raw.trim().isEmpty() || "null".equalsIgnoreCase(raw.trim())) {
            return new JSONObject();
        }
        try {
            return new JSONObject(raw);
        } catch (Exception e) {
            Log.w(TAG, "Failed to parse violation payload JSON", e);
            return new JSONObject();
        }
    }

    /** 从旧版中文 description 中提取 seatNumber 等结构化字段。 */
    private static JSONObject parseLegacyDescription(String typeKey, String description) {
        JSONObject payload = new JSONObject();
        if (description == null) {
            return payload;
        }
        try {
            if ("missed_check_in".equals(typeKey)) {
                Matcher m = Pattern.compile("预约座位 (\\d+) 号，未在规定时间内签到").matcher(description);
                if (m.find()) {
                    payload.put("seatNumber", Integer.parseInt(m.group(1)));
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Failed to parse legacy violation description", e);
        }
        return payload;
    }

    /** 按 typeKey 取违规类型展示名。 */
    private static String localizeType(String typeKey) {
        String key = "violation.type." + camel(typeKey);
        String value = t(key);
        if (value != null && !value.isEmpty() && !key.equals(value)) {
            return value;
        }
        return violationTypeFallback(typeKey);
    }

    /** i18n 缺失时的类型文案兜底。 */
    private static String violationTypeFallback(String typeKey) {
        switch (typeKey) {
            case "missed_check_in":
                return t("violation.type.missedCheckIn");
            case "seat_hogging":
                return t("violation.type.seatHogging");
            case "no_release":
                return t("violation.type.noRelease");
            default:
                return typeKey != null ? typeKey.replace('_', ' ') : "";
        }
    }

    /** 将空或字面量 "null" 的 typeKey 规范为 null。 */
    private static String normalizeKey(String key) {
        if (key == null || key.isEmpty() || "null".equalsIgnoreCase(key)) {
            return null;
        }
        return key;
    }

    /** 按 typeKey 与 payload 生成本地化违规描述。 */
    private static String localizeDescription(String typeKey, JSONObject payload, String fallback) {
        switch (typeKey) {
            case "missed_check_in":
                int seat = payload.optInt("seatNumber", 0);
                if (seat > 0) {
                    return String.format(Locale.US, t("violation.desc.missedCheckIn"), seat);
                }
                break;
            case "seat_hogging":
                return t("violation.desc.seatHogging");
            case "no_release":
                return t("violation.desc.noRelease");
            default:
                break;
        }
        return fallback;
    }

    /** 处罚说明本地化（如「记录1次违规」）。 */
    private static String localizePenalty(String penalty) {
        if (penalty == null) {
            return "";
        }
        if ("记录1次违规".equals(penalty.trim())) {
            return t("violation.penalty.once");
        }
        return penalty;
    }

    /** missed_check_in → missedCheckIn，用于拼接 i18n 键名。 */
    private static String camel(String typeKey) {
        if (typeKey == null || !typeKey.contains("_")) {
            return typeKey;
        }
        String[] parts = typeKey.split("_");
        StringBuilder sb = new StringBuilder(parts[0]);
        for (int i = 1; i < parts.length; i++) {
            if (parts[i].isEmpty()) {
                continue;
            }
            sb.append(Character.toUpperCase(parts[i].charAt(0)));
            if (parts[i].length() > 1) {
                sb.append(parts[i].substring(1));
            }
        }
        return sb.toString();
    }

    /** 当前语言 i18n 快捷访问。 */
    private static String t(String key) {
        return AppSettingsManager.get().t(key);
    }
}
