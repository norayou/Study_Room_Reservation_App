package com.studyroom.app.data;

/** 预约订单实体，字段与后端 OrderDto 对应。 */
public class Order {
    public int id;
    public int roomId;
    /** 展示用名称，可由 {@link com.studyroom.app.util.RoomMapper} 本地化刷新。 */
    public String roomName;
    public String location;
    public int seatNumber;
    /** yyyy-MM-dd */
    public String date;
    /** HH:mm-HH:mm，如 08:00-12:00 */
    public String timeSlot;
    /** pending / ongoing / completed / cancelled */
    public String status;
    public String checkInTime;
    /** 已用/总时长展示文案，如 2小时30分钟。 */
    public String duration;
    /** 待签到截止时刻（HH:mm），与预约日期组合用于倒计时。 */
    public String checkInDeadline;
    /** 延长时段后服务端返回的说明，可选。 */
    public String extendNote;
    /** ongoing 订单是否可续时（由列表接口返回，null 表示非 ongoing）。 */
    public Boolean canExtend;

    public Order(int id, int roomId, String roomName, String location, int seatNumber, String date,
                 String timeSlot, String status, String checkInTime, String duration, String checkInDeadline) {
        this.id = id;
        this.roomId = roomId;
        this.roomName = roomName;
        this.location = location;
        this.seatNumber = seatNumber;
        this.date = date;
        this.timeSlot = timeSlot;
        this.status = status;
        this.checkInTime = checkInTime;
        this.duration = duration;
        this.checkInDeadline = checkInDeadline;
    }
}
