package com.studyroom.app.data;

/** 用户违规记录实体，字段与后端 ViolationDto 对应。 */
public class Violation {
    public final int id;
    public final String type;
    public final String description;
    public final String date;
    public final String time;
    public final String penalty;
    /** active / resolved 等状态。 */
    public final String status;
    /** 结构化类型键，如 missed_check_in；旧数据可能为空。 */
    public final String typeKey;
    /** JSON 字符串，供 {@link com.studyroom.app.util.ViolationMapper} 格式化描述。 */
    public final String payload;

    /** 构造违规记录展示模型。 */
    public Violation(int id, String type, String description, String date, String time,
                     String penalty, String status, String typeKey, String payload) {
        this.id = id;
        this.type = type;
        this.description = description;
        this.date = date;
        this.time = time;
        this.penalty = penalty;
        this.status = status;
        this.typeKey = typeKey;
        this.payload = payload;
    }
}
