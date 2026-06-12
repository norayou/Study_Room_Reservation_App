package com.studyroom.app.dto;

import lombok.Builder;
import lombok.Getter;

/** 自习室列表/详情 API 响应。 */
@Getter
@Builder
public class StudyRoomDto {
    private Long id;
    private String name;
    private String building;
    private String floor;
    private String location;
    private String description;
    private String coverImageUrl;
    private String locationLabel;
    private Integer total;
    private Integer available;
    private Boolean hasSocket;
    private Boolean isSilent;
    private Boolean isOpen;
    private Integer todayHeat;
    private String openTime;
    private Boolean hot;
}
