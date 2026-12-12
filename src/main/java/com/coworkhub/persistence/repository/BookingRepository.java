package com.coworkhub.persistence.repository;

import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.entity.BookingStatus;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    boolean existsByRoomId(Long roomId);

    boolean existsByMemberId(Long memberId);

    @EntityGraph(attributePaths = {"room", "room.location", "member", "member.membershipPlan", "items", "items.additionalService"})
    @Query("SELECT b FROM Booking b WHERE b.id = :id")
    Optional<Booking> findByIdWithDetails(@Param("id") Long id);

    @Query("SELECT b.member.id FROM Booking b WHERE b.id = :id")
    Optional<Long> findMemberIdByBookingId(@Param("id") Long id);

    @EntityGraph(attributePaths = {"room", "room.location", "member", "member.membershipPlan", "items", "items.additionalService"})
    @Query("""
            SELECT DISTINCT b FROM Booking b
            WHERE (:memberId IS NULL OR b.member.id = :memberId)
              AND (:roomId IS NULL OR b.room.id = :roomId)
              AND (:status IS NULL OR b.status = :status)
              AND (:dayStart IS NULL OR (b.startTime >= :dayStart AND b.startTime < :dayEnd))
            ORDER BY b.startTime DESC
            """)
    List<Booking> findFilteredWithDetails(
            @Param("memberId") Long memberId,
            @Param("roomId") Long roomId,
            @Param("status") BookingStatus status,
            @Param("dayStart") LocalDateTime dayStart,
            @Param("dayEnd") LocalDateTime dayEnd
    );

    @Query("""
            SELECT CASE WHEN COUNT(b) > 0 THEN true ELSE false END
            FROM Booking b
            WHERE b.room.id = :roomId
              AND b.status IN :activeStatuses
              AND b.startTime < :endTime
              AND b.endTime > :startTime
            """)
    boolean existsOverlappingBooking(
            @Param("roomId") Long roomId,
            @Param("activeStatuses") Collection<BookingStatus> activeStatuses,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );

    @Query("""
            SELECT DISTINCT b.room.id
            FROM Booking b
            WHERE b.room.location.id = :locationId
              AND b.status IN :activeStatuses
              AND b.startTime < :endTime
              AND b.endTime > :startTime
            """)
    List<Long> findOccupiedRoomIds(
            @Param("locationId") Long locationId,
            @Param("activeStatuses") Collection<BookingStatus> activeStatuses,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );

    long countByMemberIdAndStatusInAndEndTimeAfter(Long memberId, Collection<BookingStatus> statuses, LocalDateTime now);

    @Query("""
            SELECT b FROM Booking b
            WHERE b.member.id = :memberId
              AND b.status IN :billableStatuses
              AND b.startTime >= :monthStart
              AND b.startTime < :monthEnd
            """)
    List<Booking> findMemberBookingsInMonth(
            @Param("memberId") Long memberId,
            @Param("billableStatuses") Collection<BookingStatus> billableStatuses,
            @Param("monthStart") LocalDateTime monthStart,
            @Param("monthEnd") LocalDateTime monthEnd
    );
}
