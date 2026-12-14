package com.coworkhub.persistence.repository;

import com.coworkhub.persistence.entity.Member;
import com.coworkhub.persistence.entity.MemberStatus;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MemberRepository extends JpaRepository<Member, Long> {

    boolean existsByMembershipPlanId(Long membershipPlanId);

    boolean existsByDocumentNumber(String documentNumber);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    @EntityGraph(attributePaths = {"membershipPlan", "userAccount"})
    @Query("""
            SELECT m FROM Member m
            WHERE (:name IS NULL OR LOWER(m.fullName) LIKE LOWER(CONCAT('%', :name, '%')))
              AND (:status IS NULL OR m.status = :status)
            ORDER BY m.id
            """)
    List<Member> findFilteredWithDetails(@Param("name") String name, @Param("status") MemberStatus status);

    @EntityGraph(attributePaths = {"membershipPlan", "userAccount"})
    @Query("SELECT m FROM Member m WHERE m.id = :id")
    Optional<Member> findByIdWithDetails(@Param("id") Long id);

    /**
     * Bloqueo pesimista por miembro para serializar las reservas de un mismo miembro
     * y proteger RN-06 y el calculo de horas de RN-07 ante solicitudes concurrentes.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM Member m WHERE m.id = :id")
    Optional<Member> findByIdForUpdate(@Param("id") Long id);
}
