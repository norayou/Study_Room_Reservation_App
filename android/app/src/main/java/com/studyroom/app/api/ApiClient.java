package com.studyroom.app.api;

import android.util.Log;

import com.studyroom.app.util.AppSettingsManager;
import com.studyroom.app.util.I18nManager;
import com.studyroom.app.util.TokenRefreshCoordinator;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * 基于 {@link HttpURLConnection} 的 REST 客户端，统一 JSON 请求/响应与 Bearer Token。
 */
public final class ApiClient {

    private static final String TAG = "ApiClient";

    private ApiClient() {}

    /** POST 请求，无需 Token（如登录/注册）。 */
    public static JSONObject post(String path, JSONObject body) throws Exception {
        return request("POST", path, body, null, null);
    }

    /** POST 请求，携带 Bearer Token。 */
    public static JSONObject post(String path, JSONObject body, String token) throws Exception {
        return request("POST", path, body, token, null);
    }

    /** GET 请求，携带 Bearer Token。 */
    public static JSONObject get(String path, String token) throws Exception {
        return request("GET", path, null, token, null);
    }

    /** GET 请求，支持 query 参数（如 date、timeSlot）。 */
    public static JSONObject get(String path, String token, Map<String, String> query) throws Exception {
        return request("GET", path, null, token, query);
    }

    /** PUT 请求，携带 Bearer Token。 */
    public static JSONObject put(String path, JSONObject body, String token) throws Exception {
        return request("PUT", path, body, token, null);
    }

    /** DELETE 请求，无响应体时返回空 JSONObject。 */
    public static void delete(String path, String token) throws Exception {
        request("DELETE", path, null, token, null);
    }

    /** 发起 HTTP 请求；非 2xx 时解析 message 字段并抛出 {@link ApiException}。 */
    private static JSONObject request(String method, String path, JSONObject body, String token,
                                      Map<String, String> query) throws Exception {
        return request(method, path, body, token, query, true);
    }

    /**
     * 发起 HTTP 请求；401 且允许续期时先 refresh 一次再重试，仍失败则抛出 {@link ApiException}。
     */
    private static JSONObject request(String method, String path, JSONObject body, String token,
                                      Map<String, String> query, boolean retryOnUnauthorized) throws Exception {
        String url = ApiConfig.BASE_URL + path;
        if (query != null && !query.isEmpty()) {
            StringBuilder sb = new StringBuilder(url).append(url.contains("?") ? "&" : "?");
            boolean first = true;
            for (Map.Entry<String, String> e : query.entrySet()) {
                if (!first) {
                    sb.append("&");
                }
                first = false;
                sb.append(URLEncoder.encode(e.getKey(), "UTF-8"));
                sb.append("=");
                sb.append(URLEncoder.encode(e.getValue(), "UTF-8"));
            }
            url = sb.toString();
        }

        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setRequestMethod(method);
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(15000);
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        conn.setRequestProperty("Accept", "application/json");
        if (token != null && !token.isEmpty()) {
            conn.setRequestProperty("Authorization", "Bearer " + token);
        }
        if (body != null) {
            conn.setDoOutput(true);
            byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(bytes);
            }
        }
        int code = conn.getResponseCode();
        InputStream stream = code >= 200 && code < 300
                ? conn.getInputStream()
                : conn.getErrorStream();
        String responseBody = readStream(stream);
        conn.disconnect();
        if (code >= 200 && code < 300) {
            if (responseBody == null || responseBody.isEmpty()) {
                return new JSONObject();
            }
            return new JSONObject(responseBody);
        }
        String message = t("api.requestFailed");
        try {
            JSONObject err = new JSONObject(responseBody);
            if (err.has("message")) {
                message = err.getString("message");
            }
        } catch (Exception e) {
            Log.w(TAG, "Failed to parse error response body", e);
            if (code == 401) {
                message = t("api.sessionExpired");
            }
        }
        if (code == 401 && token != null && !token.isEmpty()) {
            if (retryOnUnauthorized && canRetryAfterRefresh(path)) {
                String newToken = TokenRefreshCoordinator.refreshIfNeeded(token);
                if (newToken != null && !newToken.isEmpty()) {
                    return request(method, path, body, newToken, query, false);
                }
            }
            throw new ApiException(message, 401);
        }
        if (code == 403) {
            throw new ApiException(message, 403);
        }
        throw new ApiException(message, code);
    }

    /** 读取 HTTP 响应体为 UTF-8 字符串。 */
    private static String readStream(InputStream stream) throws Exception {
        if (stream == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }

    /** 登录/注册/续期接口本身不再触发自动 refresh，避免递归。 */
    private static boolean canRetryAfterRefresh(String path) {
        return path != null
                && !path.contains("/auth/refresh")
                && !path.contains("/auth/login")
                && !path.contains("/auth/register");
    }

    /** 无 Activity 上下文时的 i18n 快捷访问（如网络层默认错误文案）。 */
    private static String t(String key) {
        String lang = "zh-CN";
        AppSettingsManager settings = AppSettingsManager.get();
        if (settings != null) {
            lang = settings.getLanguage();
        }
        return I18nManager.translate(lang, key);
    }
}
