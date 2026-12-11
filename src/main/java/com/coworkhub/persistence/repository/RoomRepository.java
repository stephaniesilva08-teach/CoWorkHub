package com.coworkhub.persistence.repository;

import com.coworkhub.persistence.entity.Room;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoomRepository extends JpaRepository<Room, Long> {

    boolean existsByLocationId(Long locationId);

    boolean existsByLocationIdAndNameIgnoreCase(Long locationId, String name);

    boolean existsByLocationIdAndNameIgnoreCaseAndIdNot(Long locationId, String name, Long id);

    @EntityGraph(attributePaths = {"location", "equipment"})
    @Query("SELECT r FROM Room r ORDER BY r.id")
    List<Room> findAllWithDetails();

    @EntityGraph(attributePaths = {"location", "equipment"})
    @Query("SELECT r FROM Room r WHERE r.location.id = :locationId ORDER BY r.id")
    List<Room> findByLocationIdWithDetails(@Param("locationId") Long locationId);

    @EntityGraph(attributePaths = {"location", "equipment"})
    @Query("SELECT r FROM Room r WHERE r.id = :id")
    Optional<Room> findByIdWithDetails(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Room r JOIN FETCH r.location WHERE r.id = :id")
    Optional<Room> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"location", "equipment"})
    @Query("SELECT r FROM Room r WHERE r.location.id = :locationId AND r.active = true AND (:minCapacity IS NULL OR r.capacity >= :minCapacity) ORDER BY r.id")
    List<Room> findActiveByLocationAndMinCapacity(@Param("locationId") Long locationId, @Param("minCapacity") Integer minCapacity);
}
