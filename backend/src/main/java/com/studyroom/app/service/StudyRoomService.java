package com.studyroom.app.service;

import com.studyroom.app.dto.SeatDto;
import com.studyroom.app.dto.StudyRoomDto;
import com.studyroom.app.entity.Reservation;
import com.studyroom.app.entity.StudyRoom;
import com.studyroom.app.exception.BusinessException;
import com.studyroom.app.repository.ReservationRepository;
import com.studyroom.app.repository.StudyRoomRepository;
import com.studyroom.app.util.RoomHeatUtils;
import com.studyroom.app.util.SeatUtils;
import com.studyroom.app.util.TimeUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/** 自习室与座位可用性查询，结合当日 pending/ongoing 预约计算余座。 */
@Service
public class StudyRoomService {

    private final StudyRoomRepository studyRoomRepository;
    private final ReservationRepository reservationRepository;

    public StudyRoomService(
            StudyRoomRepository studyRoomRepository,
            ReservationRepository reservationRepository
    ) {
        this.studyRoomRepository = studyRoomRepository;
        this.reservationRepository = reservationRepository;
    }

    /** 全部自习室列表，按 date/timeSlot 计算各室剩余座位。 */
    public List<StudyRoomDto> listRooms(String date, String timeSlot) {
        String resolvedDate = date != null ? date : TimeUtils.todayDateString();
        String resolvedSlot = timeSlot != null ? timeSlot : SeatUtils.DEFAULT_TIME_SLOT;
        return studyRoomRepository.findAll().stream()
                .map(room -> toDto(room, resolvedDate, resolvedSlot))
                .toList();
    }

    /** 仅返回 isHot=true 的自习室。 */
    public List<StudyRoomDto> listHotRooms(String date, String timeSlot) {
        String resolvedDate = date != null ? date : TimeUtils.todayDateString();
        String resolvedSlot = timeSlot != null ? timeSlot : SeatUtils.DEFAULT_TIME_SLOT;
        return studyRoomRepository.findAll().stream()
                .filter(room -> Boolean.TRUE.equals(room.getIsHot()))
                .map(room -> toDto(room, resolvedDate, resolvedSlot))
                .toList();
    }

    /** 单个自习室详情。 */
    public StudyRoomDto getRoom(Long id, String date, String timeSlot) {
        StudyRoom room = studyRoomRepository.findById(id)
                .orElseThrow(() -> new BusinessException("自习室不存在"));
        String resolvedDate = date != null ? date : TimeUtils.todayDateString();
        String resolvedSlot = timeSlot != null ? timeSlot : SeatUtils.DEFAULT_TIME_SLOT;
        return toDto(room, resolvedDate, resolvedSlot);
    }

    /** 指定日期时段下的座位占用网格。 */
    public List<SeatDto> getSeats(Long roomId, String date, String timeSlot) {
        StudyRoom room = studyRoomRepository.findById(roomId)
                .orElseThrow(() -> new BusinessException("自习室不存在"));
        LocalDate reservationDate = TimeUtils.parseDate(date);
        List<Reservation> orders = reservationRepository
                .findByRoomIdAndReservationDateAndStatusIn(
                        roomId, reservationDate, List.of("pending", "ongoing"));
        return SeatUtils.getSeatsForSlot(
                orders, roomId, room.getTotalSeats(), date, timeSlot);
    }

    /** 实体转 DTO，并统计 available 与今日热度（占座率）。 */
    private StudyRoomDto toDto(StudyRoom room, String date, String timeSlot) {
        LocalDate reservationDate = TimeUtils.parseDate(date);
        List<String> activeStatuses = List.of("pending", "ongoing");
        List<Reservation> orders = reservationRepository
                .findByRoomIdAndReservationDateAndStatusIn(
                        room.getId(), reservationDate, activeStatuses);
        List<SeatDto> seats = SeatUtils.getSeatsForSlot(
                orders, room.getId(), room.getTotalSeats(), date, timeSlot);
        int available = Math.min(SeatUtils.countAvailableSeats(seats), room.getTotalSeats());
        int occupiedToday = SeatUtils.countDistinctOccupiedSeats(orders);
        int todayHeat = RoomHeatUtils.computeHeat(occupiedToday, room.getTotalSeats());

        return StudyRoomDto.builder()
                .id(room.getId())
                .name(room.getName())
                .building(room.getBuilding())
                .floor(room.getFloor())
                .location(room.getLocation())
                .description(room.getDescription())
                .coverImageUrl(room.getCoverImageUrl())
                .locationLabel(formatLocationLabel(room))
                .total(room.getTotalSeats())
                .available(available)
                .hasSocket(room.getHasSocket())
                .isSilent(room.getIsSilent())
                .isOpen(room.getIsOpen())
                .todayHeat(todayHeat)
                .openTime(room.getOpenTime())
                .hot(Boolean.TRUE.equals(room.getIsHot()))
                .build();
    }

    /** 拼接 location · building · floor 展示串。 */
    private static String formatLocationLabel(StudyRoom room) {
        if (room.getLocation() == null || room.getBuilding() == null || room.getFloor() == null) {
            return null;
        }
        return room.getLocation() + " · " + room.getBuilding() + " · " + room.getFloor();
    }
}
