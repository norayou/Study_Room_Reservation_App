package com.studyroom.app.dto;

import lombok.Getter;
import lombok.Setter;

/** 管理后台更新自习室请求体（字段均可选）。 */
@Getter
@Setter
public class UpdateStudyRoomRequest {
    private String name;
    private String building;
    private String floor;
    private String location;
    private String description;
    private String coverImageUrl;
    private Integer totalSeats;
    private Boolean hasSocket;
    private Boolean isSilent;
    private Boolean isOpen;
    private Integer todayHeat;
    private String openTime;
    private Boolean isHot;
}
