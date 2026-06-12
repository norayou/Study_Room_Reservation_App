package com.studyroom.app.controller;

import com.studyroom.app.dto.SeatDto;
import com.studyroom.app.dto.StudyRoomDto;
import com.studyroom.app.service.StudyRoomService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 自习室列表与座位查询（GET 接口公开）。 */
@RestController
@RequestMapping("/api/rooms")
public class StudyRoomController {

    private final StudyRoomService studyRoomService;

    public StudyRoomController(StudyRoomService studyRoomService) {
        this.studyRoomService = studyRoomService;
    }

    @GetMapping
    /** 全部自习室；传入 date/timeSlot 时返回该时段剩余座位数。 */
    public Map<String, List<StudyRoomDto>> listRooms(
            @RequestParam(required = false) String date,
            @RequestParam(required = false) String timeSlot
    ) {
        return Map.of("items", studyRoomService.listRooms(date, timeSlot));
    }

    @GetMapping("/hot")
    /** 首页热门自习室（isHot=true；todayHeat 为当日占座率）。 */
    public Map<String, List<StudyRoomDto>> listHotRooms(
            @RequestParam(required = false) String date,
            @RequestParam(required = false) String timeSlot
    ) {
        return Map.of("items", studyRoomService.listHotRooms(date, timeSlot));
    }

    @GetMapping("/{id}")
    /** 单个自习室详情（含开放状态、描述等）。 */
    public StudyRoomDto getRoom(
            @PathVariable Long id,
            @RequestParam(required = false) String date,
            @RequestParam(required = false) String timeSlot
    ) {
        return studyRoomService.getRoom(id, date, timeSlot);
    }

    @GetMapping("/{id}/seats")
    /** 座位网格及 available 总数，供选座页渲染。 */
    public Map<String, Object> getSeats(
            @PathVariable Long id,
            @RequestParam String date,
            @RequestParam String timeSlot
    ) {
        List<SeatDto> seats = studyRoomService.getSeats(id, date, timeSlot);
        int available = (int) seats.stream().filter(s -> "available".equals(s.getStatus())).count();
        return Map.of("items", seats, "available", available);
    }
}
