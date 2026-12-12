package com.coworkhub.business.service;

import com.coworkhub.business.dto.MemberConsumptionResponse;
import com.coworkhub.business.dto.MemberCreateRequest;
import com.coworkhub.business.dto.MemberResponse;
import com.coworkhub.business.dto.MemberUpdateRequest;
import com.coworkhub.persistence.entity.MemberStatus;
import java.time.YearMonth;
import java.util.List;

public interface MemberService {

    List<MemberResponse> findAll(String nombre, MemberStatus estado);

    MemberResponse findById(Long id);

    MemberResponse create(MemberCreateRequest request);

    MemberResponse update(Long id, MemberUpdateRequest request);

    MemberResponse suspend(Long id);

    MemberResponse activate(Long id);

    void delete(Long id);

    MemberConsumptionResponse getMonthlyConsumption(Long id, YearMonth month);
}
