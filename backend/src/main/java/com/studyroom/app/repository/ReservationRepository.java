package com.studyroom.app.repository;

import com.studyroom.app.entity.Reservation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

/** 预约数据访问层。 */
public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    List<Reservation> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<Reservation> findByUserIdAndStatusOrderByCreatedAtDesc(Long userId, String status);

    List<Reservation> findByUserIdAndReservationDateAndStatusIn(
            Long userId, LocalDate reservationDate, List<String> statuses);

    List<Reservation> findByRoomIdAndReservationDate(Long roomId, LocalDate reservationDate);

    List<Reservation> findByRoomIdAndReservationDateAndStatusIn(
            Long roomId, LocalDate reservationDate, List<String> statuses);

    /** 行级锁：防止同室同日并发预约重叠时段竞态双订。 */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Reservation r WHERE r.roomId = :roomId "
            + "AND r.reservationDate = :date AND r.status IN :statuses")
    List<Reservation> findActiveByRoomAndDateForUpdate(
            @Param("roomId") Long roomId,
            @Param("date") LocalDate date,
            @Param("statuses") List<String> statuses);

    List<Reservation> findAllByOrderByCreatedAtDesc();

    long countByReservationDate(LocalDate reservationDate);

    long countByStatus(String status);

    boolean existsByRoomIdAndStatusIn(Long roomId, List<String> statuses);

    boolean existsByUserIdAndStatusIn(Long userId, List<String> statuses);

    void deleteByUserId(Long userId);

    List<Reservation> findByStatusAndReservationDate(String status, LocalDate reservationDate);

    List<Reservation> findByStatus(String status);

    long countByRoomIdAndReservationDateAndStatusIn(Long roomId, LocalDate reservationDate, List<String> statuses);

    /** 仅当仍为 ongoing 时标记 completed，返回受影响行数（幂等，防多实例重复处理）。 */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Reservation r SET r.status = 'completed', r.duration = :duration, "
            + "r.checkInDeadline = null WHERE r.id = :id AND r.status = 'ongoing'")
    int completeOngoingIfStillActive(@Param("id") Long id, @Param("duration") String duration);

    /** 仅当仍为 pending 时取消，返回受影响行数（幂等，防多实例重复处理）。 */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Reservation r SET r.status = 'cancelled', r.checkInDeadline = null "
            + "WHERE r.id = :id AND r.status = 'pending'")
    int cancelPendingIfStillActive(@Param("id") Long id);

    long countByRoomIdAndStatusIn(Long roomId, List<String> statuses);

    void deleteByRoomId(Long roomId);
}
