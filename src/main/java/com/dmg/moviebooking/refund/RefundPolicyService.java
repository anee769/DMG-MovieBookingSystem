package com.dmg.moviebooking.refund;

import com.dmg.moviebooking.common.exception.ApiExceptions.ConflictException;
import com.dmg.moviebooking.common.exception.ApiExceptions.NotFoundException;
import com.dmg.moviebooking.refund.RefundPolicy.RefundRule;
import com.dmg.moviebooking.refund.RefundRepositories.RefundPolicyRepository;
import com.dmg.moviebooking.refund.dto.RefundDtos.RefundPolicyRequest;
import com.dmg.moviebooking.refund.dto.RefundDtos.RefundPolicyResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RefundPolicyService {

    private final RefundPolicyRepository refundPolicyRepository;

    public RefundPolicyService(RefundPolicyRepository refundPolicyRepository) {
        this.refundPolicyRepository = refundPolicyRepository;
    }

    @Transactional
    public RefundPolicyResponse create(RefundPolicyRequest req) {
        refundPolicyRepository.findByName(req.name()).ifPresent(p -> {
            throw new ConflictException("Refund policy already exists: " + req.name());
        });
        RefundPolicy policy = new RefundPolicy(req.name());
        req.rules().forEach(r ->
                policy.getRules().add(new RefundRule(r.minHoursBeforeShow(), r.refundPercentage())));
        return RefundPolicyResponse.from(refundPolicyRepository.save(policy));
    }

    @Transactional(readOnly = true)
    public List<RefundPolicyResponse> list() {
        return refundPolicyRepository.findAll().stream().map(RefundPolicyResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public RefundPolicy require(Long id) {
        return refundPolicyRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Refund policy not found: " + id));
    }
}
