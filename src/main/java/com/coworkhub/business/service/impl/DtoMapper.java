package com.coworkhub.business.service.impl;

import com.coworkhub.business.dto.AdditionalServiceResponse;
import com.coworkhub.business.dto.BookingItemResponse;
import com.coworkhub.business.dto.BookingResponse;
import com.coworkhub.business.dto.EquipmentResponse;
import com.coworkhub.business.dto.LocationResponse;
import com.coworkhub.business.dto.MemberResponse;
import com.coworkhub.business.dto.MembershipPlanResponse;
import com.coworkhub.business.dto.RoomResponse;
import com.coworkhub.persistence.entity.AdditionalService;
import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.entity.BookingItem;
import com.coworkhub.persistence.entity.Equipment;
import com.coworkhub.persistence.entity.Location;
import com.coworkhub.persistence.entity.Member;
import com.coworkhub.persistence.entity.MembershipPlan;
import com.coworkhub.persistence.entity.Room;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;

/**
 * Utilidad compartida para mapear entidades JPA a DTOs de salida.
 */
final class DtoMapper {

    private DtoMapper() {
    }

    static LocationResponse toLocationResponse(Location location) {
        return new LocationResponse(
                location.getId(),
                location.getName(),
                location.getCity(),
                location.getAddress(),
                location.getOpeningTime(),
                location.getClosingTime()
        );
    }

    static EquipmentResponse toEquipmentResponse(Equipment equipment) {
        return new EquipmentResponse(equipment.getId(), equipment.getName());
    }

    static RoomResponse toRoomResponse(Room room) {
        List<EquipmentResponse> equipmentList = room.getEquipment().stream()
                .sorted(Comparator.comparing(Equipment::getId))
                .map(DtoMapper::toEquipmentResponse)
                .toList();
        return new RoomResponse(
                room.getId(),
                room.getName(),
                room.getType(),
                room.getCapacity(),
                room.getHourlyRate(),
                room.getActive(),
                room.getLocation().getId(),
                room.getLocation().getName(),
                equipmentList
        );
    }

    static AdditionalServiceResponse toAdditionalServiceResponse(AdditionalService service) {
        return new AdditionalServiceResponse(service.getId(), service.getName(), service.getUnitPrice());
    }

    static MembershipPlanResponse toMembershipPlanResponse(MembershipPlan plan) {
        return new MembershipPlanResponse(
                plan.getId(),
                plan.getName(),
                plan.getIncludedHoursPerMonth(),
                plan.getOverageDiscount(),
                plan.getMaxActiveBookings()
        );
    }

    static MemberResponse toMemberResponse(Member member) {
        String username = member.getUserAccount() != null ? member.getUserAccount().getUsername() : null;
        return new MemberResponse(
                member.getId(),
                member.getDocumentNumber(),
                member.getFullName(),
                member.getEmail(),
                member.getStatus(),
                member.getMembershipPlan().getId(),
                member.getMembershipPlan().getName(),
                username
        );
    }

    static BookingResponse toBookingResponse(Booking booking) {
        List<BookingItemResponse> itemResponses = booking.getItems().stream()
                .map(DtoMapper::toBookingItemResponse)
                .toList();
        return new BookingResponse(
                booking.getId(),
                booking.getStartTime(),
                booking.getEndTime(),
                booking.getAttendees(),
                booking.getStatus(),
                booking.getRoomCost(),
                booking.getServicesCost(),
                booking.getTotalCost(),
                booking.getCancellationFee(),
                booking.getRoom().getId(),
                booking.getRoom().getName(),
                booking.getRoom().getLocation().getId(),
                booking.getRoom().getLocation().getName(),
                booking.getMember().getId(),
                booking.getMember().getFullName(),
                itemResponses
        );
    }

    private static BookingItemResponse toBookingItemResponse(BookingItem item) {
        BigDecimal subtotal = item.getAppliedUnitPrice()
                .multiply(BigDecimal.valueOf(item.getQuantity()))
                .setScale(2, RoundingMode.HALF_UP);
        return new BookingItemResponse(
                item.getAdditionalService().getId(),
                item.getAdditionalService().getName(),
                item.getQuantity(),
                item.getAppliedUnitPrice(),
                subtotal
        );
    }
}
