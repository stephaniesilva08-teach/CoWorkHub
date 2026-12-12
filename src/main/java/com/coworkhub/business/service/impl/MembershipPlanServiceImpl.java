package com.coworkhub.business.service.impl;

import com.coworkhub.business.dto.MembershipPlanRequest;
import com.coworkhub.business.dto.MembershipPlanResponse;
import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.business.exception.ResourceNotFoundException;
import com.coworkhub.business.service.MembershipPlanService;
import com.coworkhub.persistence.entity.MembershipPlan;
import com.coworkhub.persistence.repository.MemberRepository;
import com.coworkhub.persistence.repository.MembershipPlanRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MembershipPlanServiceImpl implements MembershipPlanService {

    private final MembershipPlanRepository membershipPlanRepository;
    private final MemberRepository memberRepository;

    public MembershipPlanServiceImpl(MembershipPlanRepository membershipPlanRepository, MemberRepository memberRepository) {
        this.membershipPlanRepository = membershipPlanRepository;
        this.memberRepository = memberRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<MembershipPlanResponse> findAll() {
        return membershipPlanRepository.findAll().stream()
                .map(DtoMapper::toMembershipPlanResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MembershipPlanResponse findById(Long id) {
        return membershipPlanRepository.findById(id)
                .map(DtoMapper::toMembershipPlanResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Plan de membresia no encontrado con id: " + id));
    }

    @Override
    @Transactional
    public MembershipPlanResponse create(MembershipPlanRequest request) {
        String trimmed = request.name().trim();
        if (membershipPlanRepository.existsByNameIgnoreCase(trimmed)) {
            throw new BusinessRuleException("RN-11", "Ya existe un plan de membresia con ese nombre");
        }
        MembershipPlan plan = new MembershipPlan(
                trimmed,
                request.includedHoursPerMonth(),
                request.overageDiscount(),
                request.maxActiveBookings()
        );
        return DtoMapper.toMembershipPlanResponse(membershipPlanRepository.save(plan));
    }

    @Override
    @Transactional
    public MembershipPlanResponse update(Long id, MembershipPlanRequest request) {
        MembershipPlan plan = membershipPlanRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Plan de membresia no encontrado con id: " + id));
        String trimmed = request.name().trim();
        if (membershipPlanRepository.existsByNameIgnoreCaseAndIdNot(trimmed, id)) {
            throw new BusinessRuleException("RN-11", "Ya existe un plan de membresia con ese nombre");
        }
        plan.setName(trimmed);
        plan.setIncludedHoursPerMonth(request.includedHoursPerMonth());
        plan.setOverageDiscount(request.overageDiscount());
        plan.setMaxActiveBookings(request.maxActiveBookings());
        return DtoMapper.toMembershipPlanResponse(membershipPlanRepository.save(plan));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        MembershipPlan plan = membershipPlanRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Plan de membresia no encontrado con id: " + id));
        if (memberRepository.existsByMembershipPlanId(id)) {
            throw new BusinessRuleException("RN-12", "No se puede eliminar un plan asignado a miembros");
        }
        membershipPlanRepository.delete(plan);
    }
}
