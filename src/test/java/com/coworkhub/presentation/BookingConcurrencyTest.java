package com.coworkhub.presentation;

import static org.assertj.core.api.Assertions.assertThat;

import com.coworkhub.business.dto.BookingCreateRequest;
import com.coworkhub.business.dto.BookingResponse;
import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.business.service.BookingService;
import com.coworkhub.persistence.entity.BookingStatus;
import com.coworkhub.support.AcceptanceTestSupport;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Escenario 13: dos solicitudes simultaneas sobre la misma sala y horario.
 */
class BookingConcurrencyTest extends AcceptanceTestSupport {

    @Autowired
    private BookingService bookingService;

    @Test
    @DisplayName("Escenario 13: dos solicitudes simultaneas producen una sola reserva")
    void simultaneousBookingsOnlyOneSucceeds() throws Exception {
        LocalDateTime start = tomorrow().atTime(10, 0);
        LocalDateTime end = tomorrow().atTime(11, 0);
        BookingCreateRequest anaRequest = new BookingCreateRequest(
                roomA.getId(), ana.getId(), start, end, 2, List.of()
        );
        BookingCreateRequest carlosRequest = new BookingCreateRequest(
                roomA.getId(), carlos.getId(), start, end, 2, List.of()
        );

        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Callable<String> anaTask = () -> attempt(barrier, anaRequest);
            Callable<String> carlosTask = () -> attempt(barrier, carlosRequest);
            Future<String> anaResult = executor.submit(anaTask);
            Future<String> carlosResult = executor.submit(carlosTask);

            List<String> results = List.of(
                    anaResult.get(20, TimeUnit.SECONDS),
                    carlosResult.get(20, TimeUnit.SECONDS)
            );

            assertThat(results).containsExactlyInAnyOrder("OK", "RN-01");
            assertThat(bookingRepository.findFilteredWithDetails(null, roomA.getId(), null, start, end.plusDays(1)))
                    .hasSize(1);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    @DisplayName("RN-06: dos reservas simultaneas del mismo miembro no superan maxActiveBookings")
    void simultaneousBookingsForSameMemberRespectPlanLimit() throws Exception {
        plan.setMaxActiveBookings(1);
        membershipPlanRepository.saveAndFlush(plan);

        LocalDateTime startA = tomorrow().atTime(10, 0);
        BookingCreateRequest roomARequest = new BookingCreateRequest(
                roomA.getId(), ana.getId(), startA, startA.plusHours(1), 2, List.of()
        );
        LocalDateTime startB = tomorrow().atTime(12, 0);
        BookingCreateRequest roomBRequest = new BookingCreateRequest(
                roomB.getId(), ana.getId(), startB, startB.plusHours(1), 2, List.of()
        );

        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<String> first = executor.submit(() -> attempt(barrier, roomARequest));
            Future<String> second = executor.submit(() -> attempt(barrier, roomBRequest));

            List<String> results = List.of(
                    first.get(20, TimeUnit.SECONDS),
                    second.get(20, TimeUnit.SECONDS)
            );

            assertThat(results).containsExactlyInAnyOrder("OK", "RN-06");
            assertThat(bookingRepository.countByMemberIdAndStatusInAndEndTimeAfter(
                    ana.getId(),
                    List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED),
                    LocalDateTime.now()
            )).isEqualTo(1);
        } finally {
            executor.shutdownNow();
        }
    }

    private String attempt(CyclicBarrier barrier, BookingCreateRequest request) {
        try {
            barrier.await(10, TimeUnit.SECONDS);
            BookingResponse response = bookingService.create(request);
            return response.status() == BookingStatus.PENDING ? "OK" : "ESTADO_INESPERADO";
        } catch (BusinessRuleException exception) {
            return exception.getCode();
        } catch (Exception exception) {
            return exception.getClass().getSimpleName();
        }
    }
}
