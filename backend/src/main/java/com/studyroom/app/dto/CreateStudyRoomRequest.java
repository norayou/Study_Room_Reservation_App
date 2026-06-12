package com.studyroom.app.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/** 管理后台创建自习室请求体。 */
@Getter
@Setter
public class CreateStudyRoomRequest {
    @NotBlank
    private String name;
    @NotBlank
    private String building;
    @NotBlank
    private String floor;
    @NotBlank
    private String location;
    private String description;
    private String coverImageUrl;
    @NotNull
    @Min(1)
    private Integer totalSeats;
    private Boolean hasSocket = true;
    private Boolean isSilent = true;
    private Boolean isOpen = true;
    private Integer todayHeat = 0;
    private String openTime = "08:00 - 22:00";
    private Boolean isHot = false;
}
