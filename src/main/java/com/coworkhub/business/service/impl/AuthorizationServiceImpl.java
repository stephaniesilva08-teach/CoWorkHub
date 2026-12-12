package com.coworkhub.business.service.impl;

import com.coworkhub.config.security.AuthenticatedUser;
import com.coworkhub.persistence.entity.Role;
import com.coworkhub.persistence.repository.BookingRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

/**
 * Reglas de autorizacion por propietario del recurso usadas desde @PreAuthorize.
 */
@Service("authorizationService")
public class AuthorizationServiceImpl {

    private final BookingRepository bookingRepository;

    public AuthorizationServiceImpl(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    public boolean isOwnMember(Authentication authentication, Long memberId) {
        AuthenticatedUser user = currentUser(authentication);
        return user != null
                && user.getRole() == Role.MEMBER
                && memberId != null
                && memberId.equals(user.getMemberId());
    }

    public boolean isOwnBooking(Authentication authentication, Long bookingId) {
        AuthenticatedUser user = currentUser(authentication);
        if (user == null || user.getRole() != Role.MEMBER || bookingId == null) {
            return false;
        }
        Long ownerId = bookingRepository.findMemberIdByBookingId(bookingId).orElse(null);
        return user.getMemberId() != null && user.getMemberId().equals(ownerId);
    }

    public boolean canCreateForMember(Authentication authentication, Long requestedMemberId) {
        AuthenticatedUser user = currentUser(authentication);
        if (user == null) {
            return false;
        }
        if (user.getRole() != Role.MEMBER) {
            return true;
        }
        return requestedMemberId == null || requestedMemberId.equals(user.getMemberId());
    }

    public Long resolveMemberIdForCreation(Authentication authentication, Long requestedMemberId) {
        AuthenticatedUser user = currentUser(authentication);
        if (user != null && user.getRole() == Role.MEMBER) {
            if (requestedMemberId != null && !requestedMemberId.equals(user.getMemberId())) {
                throw new AccessDeniedException("Un miembro solo puede reservar a su propio nombre");
            }
            return user.getMemberId();
        }
        return requestedMemberId;
    }

    public Long effectiveMemberFilter(Authentication authentication, Long requestedMemberId) {
        AuthenticatedUser user = currentUser(authentication);
        if (user != null && user.getRole() == Role.MEMBER) {
            if (requestedMemberId != null && !requestedMemberId.equals(user.getMemberId())) {
                throw new AccessDeniedException("Un miembro solo puede consultar sus propias reservas");
            }
            return user.getMemberId();
        }
        return requestedMemberId;
    }

    private AuthenticatedUser currentUser(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser user)) {
            return null;
        }
        return user;
    }
}
