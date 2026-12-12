package com.coworkhub.business.dto;

import java.time.LocalTime;

public record LocationResponse(
        Long id,
        String name,
        String city,
        String address,
        LocalTime openingTime,
        LocalTime closingTime
) {
}
