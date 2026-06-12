package com.studyroom.app.util;

import java.util.List;

/**
 * 自习室展示文案唯一来源（与 Android 端 zh-CN 一致）。
 */
public final class RoomCatalog {

    /** 自习室展示元数据（名称、位置等）。 */
    public record RoomMeta(
            String name,
            String building,
            String floor,
            String location,
            String description
    ) {
        /** 拼接 location · building · floor 展示串。 */
        public String formatLocation() {
            return location + " · " + building + " · " + floor;
        }
    }

    private static final List<RoomMeta> DEFAULTS = List.of(
            new RoomMeta("图书馆A区", "图书馆", "3楼", "北校区",
                    "位于图书馆三楼，环境安静，采光良好，配备空调和充足的插座。"),
            new RoomMeta("教学楼B栋", "教学楼", "2楼", "南校区",
                    "位于教学楼二楼，采光良好，部分座位配备插座。"),
            new RoomMeta("自习中心", "自习中心", "1楼", "东校区",
                    "位于自习中心一楼，静音环境，适合专注学习。"),
            new RoomMeta("图书馆B区", "图书馆", "4楼", "北校区",
                    "位于图书馆四楼，目前维护中暂停开放。"),
            new RoomMeta("教学楼C栋", "教学楼", "5楼", "南校区",
                    "位于教学楼五楼，开放时段内可自由选座。")
    );

    private RoomCatalog() {
    }

    /** 默认五间自习室的元数据列表（种子数据与 Android i18n 对齐）。 */
    public static List<RoomMeta> defaults() {
        return DEFAULTS;
    }

    /** 按 0-based 索引取默认元数据，越界时返回占位。 */
    public static RoomMeta metaByIndex(int index) {
        if (index < 0 || index >= DEFAULTS.size()) {
            return new RoomMeta("自习室", "—", "—", "—", "");
        }
        return DEFAULTS.get(index);
    }

    /** 按数据库 roomId（从 1 起）映射到默认元数据。 */
    public static RoomMeta metaByRoomId(Long roomId) {
        if (roomId == null || roomId < 1) {
            return metaByIndex(0);
        }
        return metaByIndex((int) (roomId - 1));
    }

    /** 自习室显示名称（无 DB 记录时的兜底）。 */
    public static String roomName(Long roomId) {
        return metaByRoomId(roomId).name();
    }
}
