package com.coworkhub.business.service;

import com.coworkhub.business.dto.BookingCreateRequest;
import com.coworkhub.business.dto.BookingResponse;
import com.coworkhub.business.dto.BookingServiceItemRequest;
import com.coworkhub.persistence.entity.BookingStatus;
import java.time.LocalDate;
import java.util.List;

public interface BookingService {

    BookingResponse create(BookingCreateRequest request);

    BookingResponse findById(Long id);

    List<BookingResponse> findFiltered(Long miembroId, Long salaId, LocalDate fecha, BookingStatus estado);

    BookingResponse addService(Long bookingId, BookingServiceItemRequest request);

    void removeService(Long bookingId, Long serviceId);

    BookingResponse confirm(Long bookingId);

    BookingResponse cancel(Long bookingId);

    BookingResponse complete(Long bookingId);
}
