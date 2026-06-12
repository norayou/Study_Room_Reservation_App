package com.studyroom.app.api;

import com.studyroom.app.data.Violation;

import org.json.JSONObject;

import java.util.List;

/** 违规记录 REST 接口。 */
public final class ViolationApi {

    private ViolationApi() {}

    /** 当前用户违规记录列表。 */
    public static List<Violation> listViolations(String token) throws Exception {
        JSONObject res = ApiClient.get("/violations", token);
        return ApiMappers.parseViolations(res.optJSONArray("items"));
    }
}
