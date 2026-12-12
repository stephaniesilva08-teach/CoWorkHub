package com.coworkhub.business.dto;

import com.coworkhub.persistence.entity.BookingStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record BookingResponse(
        Long id,
        LocalDateTime startTime,
        LocalDateTime endTime,
        Integer attendees,
        BookingStatus status,
        BigDecimal roomCost,
        BigDecimal servicesCost,
        BigDecimal totalCost,
        BigDecimal cancellationFee,
        Long roomId,
        String roomName,
        Long locationId,
        String locationName,
        Long memberId,
        String memberName,
        List<BookingItemResponse> items
) {
}
