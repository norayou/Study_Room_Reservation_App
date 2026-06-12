package com.studyroom.app.data;

/** 自习室列表/详情数据模型，字段与后端 StudyRoomDto 对应。 */
public class StudyRoom {
    public final int id;
    public final String name;
    public final String building;
    public final String floor;
    public final String location;
    public final int available;
    public final int total;
    public final boolean hasSocket;
    public final boolean isSilent;
    public final boolean isOpen;
    public final boolean hot;
    public final int todayHeat;
    public final String openTime;
    public final String description;
    /** 可选封面图 URL，由后端 coverImageUrl 返回。 */
    public final String coverImageUrl;

    /**
     * 简化构造：仅用于测试或占位，生产环境应使用完整构造方法。
     * 实际列表/详情均通过 {@link com.studyroom.app.util.RoomMapper#fromJson} 从 API 构建。
     */
    public StudyRoom(int id, String name, String building, String floor, String location,
                     int available, int total, boolean hasSocket, boolean isSilent, boolean isOpen) {
        this(id, name, building, floor, location, available, total, hasSocket, isSilent, isOpen,
                false, 85, "08:00 - 22:00",
                "位于" + building + floor + "，环境安静，采光良好，配备空调和充足的插座。", null);
    }

    public StudyRoom(int id, String name, String building, String floor, String location,
                     int available, int total, boolean hasSocket, boolean isSilent, boolean isOpen,
                     boolean hot, int todayHeat, String openTime, String description) {
        this(id, name, building, floor, location, available, total, hasSocket, isSilent, isOpen,
                hot, todayHeat, openTime, description, null);
    }

    public StudyRoom(int id, String name, String building, String floor, String location,
                     int available, int total, boolean hasSocket, boolean isSilent, boolean isOpen,
                     boolean hot, int todayHeat, String openTime, String description,
                     String coverImageUrl) {
        this.id = id;
        this.name = name;
        this.building = building;
        this.floor = floor;
        this.location = location;
        this.available = available;
        this.total = total;
        this.hasSocket = hasSocket;
        this.isSilent = isSilent;
        this.isOpen = isOpen;
        this.hot = hot;
        this.todayHeat = todayHeat;
        this.openTime = openTime;
        this.description = description;
        this.coverImageUrl = coverImageUrl;
    }

    /** 剩余空位占总容量百分比，用于 ProgressBar。 */
    public int getProgressPercent() {
        if (total == 0) return 0;
        return (int) ((available * 100f) / total);
    }

    /** 已预约座位数。 */
    public int getBookedCount() {
        return total - available;
    }
}
