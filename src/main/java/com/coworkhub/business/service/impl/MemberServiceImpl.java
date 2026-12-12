package com.coworkhub.business.service.impl;

import com.coworkhub.business.dto.MemberConsumptionResponse;
import com.coworkhub.business.dto.MemberCreateRequest;
import com.coworkhub.business.dto.MemberResponse;
import com.coworkhub.business.dto.MemberUpdateRequest;
import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.business.exception.ResourceNotFoundException;
import com.coworkhub.business.service.MemberService;
import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.entity.BookingStatus;
import com.coworkhub.persistence.entity.Member;
import com.coworkhub.persistence.entity.MemberStatus;
import com.coworkhub.persistence.entity.MembershipPlan;
import com.coworkhub.persistence.entity.Role;
import com.coworkhub.persistence.entity.UserAccount;
import com.coworkhub.persistence.repository.BookingRepository;
import com.coworkhub.persistence.repository.MemberRepository;
import com.coworkhub.persistence.repository.MembershipPlanRepository;
import com.coworkhub.persistence.repository.UserAccountRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MemberServiceImpl implements MemberService {

    private static final List<BookingStatus> BILLABLE_STATUSES =
            List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.COMPLETED);

    private final MemberRepository memberRepository;
    private final MembershipPlanRepository membershipPlanRepository;
    private final UserAccountRepository userAccountRepository;
    private final BookingRepository bookingRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public MemberServiceImpl(
            MemberRepository memberRepository,
            MembershipPlanRepository membershipPlanRepository,
            UserAccountRepository userAccountRepository,
            BookingRepository bookingRepository,
            PasswordEncoder passwordEncoder,
            Clock clock
    ) {
        this.memberRepository = memberRepository;
        this.membershipPlanRepository = membershipPlanRepository;
        this.userAccountRepository = userAccountRepository;
        this.bookingRepository = bookingRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<MemberResponse> findAll(String nombre, MemberStatus estado) {
        String normalizedName = (nombre == null || nombre.isBlank()) ? null : nombre.trim();
        return memberRepository.findFilteredWithDetails(normalizedName, estado).stream()
                .map(DtoMapper::toMemberResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MemberResponse findById(Long id) {
        return memberRepository.findByIdWithDetails(id)
                .map(DtoMapper::toMemberResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Miembro no encontrado con id: " + id));
    }

    @Override
    @Transactional
    public MemberResponse create(MemberCreateRequest request) {
        String doc = request.documentNumber().trim();
        String email = request.email().trim().toLowerCase();
        String username = request.username().trim();

        if (memberRepository.existsByDocumentNumber(doc)) {
            throw new BusinessRuleException("RN-11", "Ya existe un miembro con ese numero de documento");
        }
        if (memberRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessRuleException("RN-11", "Ya existe un miembro con ese email");
        }
        if (userAccountRepository.existsByUsernameIgnoreCase(username)) {
            throw new BusinessRuleException("RN-11", "Ya existe una cuenta con ese nombre de usuario");
        }

        MembershipPlan plan = membershipPlanRepository.findById(request.membershipPlanId())
                .orElseThrow(() -> new ResourceNotFoundException("Plan de membresia no encontrado con id: " + request.membershipPlanId()));

        UserAccount account = new UserAccount(username, passwordEncoder.encode(request.password()), Role.MEMBER);
        Member member = new Member(doc, request.fullName().trim(), email, MemberStatus.ACTIVE, plan, account);
        return DtoMapper.toMemberResponse(memberRepository.save(member));
    }

    @Override
    @Transactional
    public MemberResponse update(Long id, MemberUpdateRequest request) {
        Member member = memberRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Miembro no encontrado con id: " + id));
        String email = request.email().trim().toLowerCase();
        if (memberRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new BusinessRuleException("RN-11", "Ya existe un miembro con ese email");
        }
        MembershipPlan plan = membershipPlanRepository.findById(request.membershipPlanId())
                .orElseThrow(() -> new ResourceNotFoundException("Plan de membresia no encontrado con id: " + request.membershipPlanId()));

        member.setFullName(request.fullName().trim());
        member.setEmail(email);
        member.setMembershipPlan(plan);
        return DtoMapper.toMemberResponse(memberRepository.save(member));
    }

    @Override
    @Transactional
    public MemberResponse suspend(Long id) {
        Member member = memberRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Miembro no encontrado con id: " + id));
        member.setStatus(MemberStatus.SUSPENDED);
        return DtoMapper.toMemberResponse(memberRepository.save(member));
    }

    @Override
    @Transactional
    public MemberResponse activate(Long id) {
        Member member = memberRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Miembro no encontrado con id: " + id));
        member.setStatus(MemberStatus.ACTIVE);
        return DtoMapper.toMemberResponse(memberRepository.save(member));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Member member = memberRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Miembro no encontrado con id: " + id));
        if (bookingRepository.existsByMemberId(id)) {
            throw new BusinessRuleException("RN-12", "No se puede eliminar un miembro que tiene reservas registradas");
        }
        memberRepository.delete(member);
    }

    @Override
    @Transactional(readOnly = true)
    public MemberConsumptionResponse getMonthlyConsumption(Long id, YearMonth month) {
        Member member = memberRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Miembro no encontrado con id: " + id));
        YearMonth targetMonth = month != null ? month : YearMonth.now(clock);
        LocalDateTime monthStart = targetMonth.atDay(1).atStartOfDay();
        LocalDateTime monthEnd = targetMonth.plusMonths(1).atDay(1).atStartOfDay();

        List<Booking> bookings = bookingRepository.findMemberBookingsInMonth(id, BILLABLE_STATUSES, monthStart, monthEnd);
        long usedMinutes = bookings.stream()
                .mapToLong(b -> Duration.between(b.getStartTime(), b.getEndTime()).toMinutes())
                .sum();

        BigDecimal includedHours = BigDecimal.valueOf(member.getMembershipPlan().getIncludedHoursPerMonth())
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal usedHours = BigDecimal.valueOf(usedMinutes)
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
        BigDecimal remainingHours = includedHours.subtract(usedHours).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        BigDecimal overageHours = usedHours.subtract(includedHours).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        return new MemberConsumptionResponse(
                member.getId(),
                member.getFullName(),
                member.getMembershipPlan().getName(),
                targetMonth.toString(),
                includedHours,
                usedHours,
                remainingHours,
                overageHours
        );
    }
}
