package com.coworkhub.business.dto;

import com.coworkhub.persistence.entity.RoomType;
import java.math.BigDecimal;
import java.util.List;

public record RoomResponse(
        Long id,
        String name,
        RoomType type,
        Integer capacity,
        BigDecimal hourlyRate,
        Boolean active,
        Long locationId,
        String locationName,
        List<EquipmentResponse> equipment
) {
}
