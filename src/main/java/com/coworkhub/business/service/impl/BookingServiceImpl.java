package com.coworkhub.business.service.impl;

import com.coworkhub.business.dto.BookingCreateRequest;
import com.coworkhub.business.dto.BookingResponse;
import com.coworkhub.business.dto.BookingServiceItemRequest;
import com.coworkhub.business.exception.BadRequestException;
import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.business.exception.ResourceNotFoundException;
import com.coworkhub.business.service.BookingService;
import com.coworkhub.business.service.OverageRateCalculator;
import com.coworkhub.persistence.entity.AdditionalService;
import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.entity.BookingItem;
import com.coworkhub.persistence.entity.BookingStatus;
import com.coworkhub.persistence.entity.Location;
import com.coworkhub.persistence.entity.Member;
import com.coworkhub.persistence.entity.MemberStatus;
import com.coworkhub.persistence.entity.MembershipPlan;
import com.coworkhub.persistence.entity.Room;
import com.coworkhub.persistence.repository.AdditionalServiceRepository;
import com.coworkhub.persistence.repository.BookingRepository;
import com.coworkhub.persistence.repository.MemberRepository;
import com.coworkhub.persistence.repository.RoomRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingServiceImpl implements BookingService {

    private static final List<BookingStatus> ACTIVE_BOOKING_STATUSES =
            List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED);
    private static final List<BookingStatus> BILLABLE_STATUSES =
            List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.COMPLETED);
    private static final BigDecimal FIFTY_PERCENT = new BigDecimal("0.50");

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final MemberRepository memberRepository;
    private final AdditionalServiceRepository additionalServiceRepository;
    private final OverageRateCalculator overageRateCalculator;
    private final Clock clock;
    private final long minAdvanceMinutes;
    private final long minDurationMinutes;
    private final long maxDurationMinutes;
    private final long slotStepMinutes;

    public BookingServiceImpl(
            BookingRepository bookingRepository,
            RoomRepository roomRepository,
            MemberRepository memberRepository,
            AdditionalServiceRepository additionalServiceRepository,
            @Qualifier("discountedOverage") OverageRateCalculator overageRateCalculator,
            Clock clock,
            @Value("${coworkhub.booking.min-advance-minutes}") long minAdvanceMinutes,
            @Value("${coworkhub.booking.min-duration-minutes}") long minDurationMinutes,
            @Value("${coworkhub.booking.max-duration-minutes}") long maxDurationMinutes,
            @Value("${coworkhub.booking.slot-step-minutes}") long slotStepMinutes
    ) {
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
        this.memberRepository = memberRepository;
        this.additionalServiceRepository = additionalServiceRepository;
        this.overageRateCalculator = overageRateCalculator;
        this.clock = clock;
        this.minAdvanceMinutes = minAdvanceMinutes;
        this.minDurationMinutes = minDurationMinutes;
        this.maxDurationMinutes = maxDurationMinutes;
        this.slotStepMinutes = slotStepMinutes;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BookingResponse create(BookingCreateRequest request) {
        if (request.memberId() == null) {
            throw new BadRequestException("El miembro es obligatorio para crear la reserva");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        validateTemporalRules(request.startTime(), request.endTime(), now);

        // Bloqueo pesimista sobre la sala para serializar solicitudes concurrentes (RN-01)
        Room room = roomRepository.findByIdForUpdate(request.roomId())
                .orElseThrow(() -> new ResourceNotFoundException("Sala no encontrada con id: " + request.roomId()));

        validateLocationSchedule(room.getLocation(), request.startTime(), request.endTime());
        validateRoomAndCapacity(room, request.attendees());

        Member member = memberRepository.findByIdForUpdate(request.memberId())
                .orElseThrow(() -> new ResourceNotFoundException("Miembro no encontrado con id: " + request.memberId()));
        validateMemberEligibility(member, now);

        if (bookingRepository.existsOverlappingBooking(room.getId(), ACTIVE_BOOKING_STATUSES, request.startTime(), request.endTime())) {
            throw new BusinessRuleException("RN-01", "La sala ya esta reservada en ese horario");
        }

        Booking booking = new Booking();
        booking.setRoom(room);
        booking.setMember(member);
        booking.setStartTime(request.startTime());
        booking.setEndTime(request.endTime());
        booking.setAttendees(request.attendees());
        booking.setStatus(BookingStatus.PENDING);
        booking.setCancellationFee(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));

        attachInitialServices(booking, request.services());
        recalculateCosts(booking);

        Booking saved = bookingRepository.save(booking);
        return DtoMapper.toBookingResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public BookingResponse findById(Long id) {
        return bookingRepository.findByIdWithDetails(id)
                .map(DtoMapper::toBookingResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva no encontrada con id: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponse> findFiltered(Long miembroId, Long salaId, LocalDate fecha, BookingStatus estado) {
        LocalDateTime dayStart = fecha != null ? fecha.atStartOfDay() : null;
        LocalDateTime dayEnd = fecha != null ? fecha.plusDays(1).atStartOfDay() : null;
        return bookingRepository.findFilteredWithDetails(miembroId, salaId, estado, dayStart, dayEnd).stream()
                .map(DtoMapper::toBookingResponse)
                .toList();
    }

    @Override
    @Transactional
    public BookingResponse addService(Long bookingId, BookingServiceItemRequest request) {
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva no encontrada con id: " + bookingId));
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BusinessRuleException("RN-10", "Solo se pueden modificar servicios mientras la reserva esta PENDING");
        }

        AdditionalService additionalService = additionalServiceRepository.findById(request.serviceId())
                .orElseThrow(() -> new ResourceNotFoundException("Servicio adicional no encontrado con id: " + request.serviceId()));

        BookingItem existingItem = booking.getItems().stream()
                .filter(item -> item.getAdditionalService().getId().equals(additionalService.getId()))
                .findFirst()
                .orElse(null);

        if (existingItem != null) {
            existingItem.setQuantity(existingItem.getQuantity() + request.quantity());
            existingItem.setAppliedUnitPrice(additionalService.getUnitPrice());
        } else {
            booking.addItem(new BookingItem(additionalService, request.quantity(), additionalService.getUnitPrice()));
        }

        recalculateServicesAndTotal(booking);
        return DtoMapper.toBookingResponse(bookingRepository.save(booking));
    }

    @Override
    @Transactional
    public void removeService(Long bookingId, Long serviceId) {
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva no encontrada con id: " + bookingId));
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BusinessRuleException("RN-10", "Solo se pueden modificar servicios mientras la reserva esta PENDING");
        }

        BookingItem targetItem = booking.getItems().stream()
                .filter(item -> item.getAdditionalService().getId().equals(serviceId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("El servicio indicado no pertenece a la reserva"));

        booking.removeItem(targetItem);
        recalculateServicesAndTotal(booking);
        bookingRepository.save(booking);
    }

    @Override
    @Transactional
    public BookingResponse confirm(Long bookingId) {
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva no encontrada con id: " + bookingId));
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BusinessRuleException("RN-09", "Solo se puede confirmar una reserva en estado PENDING");
        }
        booking.setStatus(BookingStatus.CONFIRMED);
        return DtoMapper.toBookingResponse(bookingRepository.save(booking));
    }

    @Override
    @Transactional
    public BookingResponse cancel(Long bookingId) {
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva no encontrada con id: " + bookingId));
        if (booking.getStatus() != BookingStatus.PENDING && booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BusinessRuleException("RN-09", "Solo se pueden cancelar reservas PENDING o CONFIRMED");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        if (booking.getStartTime().isBefore(now.plusHours(2))) {
            throw new BusinessRuleException("RN-08", "No se puede cancelar con menos de 2 horas de anticipacion o una reserva ya iniciada");
        }

        BigDecimal fee = booking.getStartTime().isBefore(now.plusHours(24))
                ? booking.getRoomCost().multiply(FIFTY_PERCENT).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        booking.setCancellationFee(fee);
        booking.setStatus(BookingStatus.CANCELLED);
        return DtoMapper.toBookingResponse(bookingRepository.save(booking));
    }

    @Override
    @Transactional
    public BookingResponse complete(Long bookingId) {
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva no encontrada con id: " + bookingId));
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BusinessRuleException("RN-09", "Solo se puede completar una reserva en estado CONFIRMED");
        }
        booking.setStatus(BookingStatus.COMPLETED);
        return DtoMapper.toBookingResponse(bookingRepository.save(booking));
    }

    private void validateTemporalRules(LocalDateTime startTime, LocalDateTime endTime, LocalDateTime now) {
        if (!startTime.toLocalDate().equals(endTime.toLocalDate()) || !endTime.isAfter(startTime)) {
            throw new BusinessRuleException("RN-02", "La reserva debe iniciar y terminar el mismo dia");
        }
        if (startTime.getSecond() != 0 || startTime.getNano() != 0 || endTime.getSecond() != 0 || endTime.getNano() != 0) {
            throw new BusinessRuleException("RN-02", "Los horarios deben estar en multiplos exactos de 30 minutos");
        }
        long durationMinutes = Duration.between(startTime, endTime).toMinutes();
        if (durationMinutes < minDurationMinutes || durationMinutes > maxDurationMinutes || durationMinutes % slotStepMinutes != 0) {
            throw new BusinessRuleException("RN-02", "La reserva debe durar entre 30 minutos y 8 horas en multiplos de 30 minutos");
        }
        if (startTime.isBefore(now.plusMinutes(minAdvanceMinutes))) {
            throw new BusinessRuleException("RN-03", "La reserva debe ser futura y hacerse con al menos 1 hora de anticipacion");
        }
    }

    private void validateLocationSchedule(Location location, LocalDateTime startTime, LocalDateTime endTime) {
        if (startTime.toLocalTime().isBefore(location.getOpeningTime())
                || endTime.toLocalTime().isAfter(location.getClosingTime())) {
            throw new BusinessRuleException("RN-03", "La reserva debe estar dentro del horario de apertura y cierre de la sede");
        }
    }

    private void validateRoomAndCapacity(Room room, Integer attendees) {
        if (!Boolean.TRUE.equals(room.getActive())) {
            throw new BusinessRuleException("RN-04", "La sala seleccionada no esta activa");
        }
        if (attendees > room.getCapacity()) {
            throw new BusinessRuleException("RN-04", "La cantidad de asistentes supera la capacidad maxima de la sala");
        }
    }

    private void validateMemberEligibility(Member member, LocalDateTime now) {
        if (member.getStatus() != MemberStatus.ACTIVE) {
            throw new BusinessRuleException("RN-05", "Solo puede reservar un miembro en estado ACTIVE");
        }
        long activeBookings = bookingRepository.countByMemberIdAndStatusInAndEndTimeAfter(
                member.getId(), ACTIVE_BOOKING_STATUSES, now
        );
        if (activeBookings >= member.getMembershipPlan().getMaxActiveBookings()) {
            throw new BusinessRuleException("RN-06", "El miembro alcanzo el maximo de reservas activas futuras de su plan");
        }
    }

    private void attachInitialServices(Booking booking, List<BookingServiceItemRequest> requestedServices) {
        if (requestedServices == null || requestedServices.isEmpty()) {
            return;
        }
        Map<Long, Integer> quantitiesByService = new LinkedHashMap<>();
        for (BookingServiceItemRequest item : requestedServices) {
            quantitiesByService.merge(item.serviceId(), item.quantity(), Integer::sum);
        }
        for (Map.Entry<Long, Integer> entry : quantitiesByService.entrySet()) {
            AdditionalService service = additionalServiceRepository.findById(entry.getKey())
                    .orElseThrow(() -> new ResourceNotFoundException("Servicio adicional no encontrado con id: " + entry.getKey()));
            booking.addItem(new BookingItem(service, entry.getValue(), service.getUnitPrice()));
        }
    }

    private void recalculateCosts(Booking booking) {
        YearMonth month = YearMonth.from(booking.getStartTime());
        LocalDateTime monthStart = month.atDay(1).atStartOfDay();
        LocalDateTime monthEnd = month.plusMonths(1).atDay(1).atStartOfDay();

        long alreadyUsedMinutes = bookingRepository
                .findMemberBookingsInMonth(booking.getMember().getId(), BILLABLE_STATUSES, monthStart, monthEnd)
                .stream()
                .filter(b -> booking.getId() == null || !b.getId().equals(booking.getId()))
                .mapToLong(b -> Duration.between(b.getStartTime(), b.getEndTime()).toMinutes())
                .sum();

        MembershipPlan plan = booking.getMember().getMembershipPlan();
        long includedMinutes = plan.getIncludedHoursPerMonth() * 60L;
        long remainingIncludedMinutes = Math.max(0L, includedMinutes - alreadyUsedMinutes);
        long bookingMinutes = Duration.between(booking.getStartTime(), booking.getEndTime()).toMinutes();
        long overageMinutes = Math.max(0L, bookingMinutes - remainingIncludedMinutes);

        BigDecimal overageHours = BigDecimal.valueOf(overageMinutes)
                .divide(BigDecimal.valueOf(60), 4, RoundingMode.HALF_UP);
        BigDecimal roomCost = overageRateCalculator.calculateOverageCost(
                booking.getRoom().getHourlyRate(),
                overageHours,
                plan.getOverageDiscount()
        );
        booking.setRoomCost(roomCost);
        recalculateServicesAndTotal(booking);
    }

    private void recalculateServicesAndTotal(Booking booking) {
        BigDecimal servicesCost = booking.getItems().stream()
                .map(item -> item.getAppliedUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        booking.setServicesCost(servicesCost);
        booking.setTotalCost(booking.getRoomCost().add(servicesCost).setScale(2, RoundingMode.HALF_UP));
    }
}
