package com.studyroom.app.data;

/** 站内消息实体，字段与后端 MessageDto 对应。 */
public class MessageItem {
    public final int id;
    /** success / warning / info 等，决定列表图标样式。 */
    public final String type;
    public final String title;
    public final String content;
    /** 相对时间或绝对时间，由后端 timeLabel 提供。 */
    public final String time;
    /** 结构化事件键，如 booking_created；旧数据可能为空。 */
    public final String eventKey;
    /** JSON 字符串，供 {@link com.studyroom.app.util.MessageMapper} 格式化正文。 */
    public final String payload;
    public boolean isRead;

    /** 构造消息列表项；isRead 可在点击后由 UI 层就地修改。 */
    public MessageItem(int id, String type, String title, String content, String time,
                       String eventKey, String payload, boolean isRead) {
        this.id = id;
        this.type = type;
        this.title = title;
        this.content = content;
        this.time = time;
        this.eventKey = eventKey;
        this.payload = payload;
        this.isRead = isRead;
    }
}
