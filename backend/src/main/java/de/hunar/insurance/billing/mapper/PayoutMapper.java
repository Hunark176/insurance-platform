package de.hunar.insurance.billing.mapper;

import de.hunar.insurance.billing.domain.Payout;
import de.hunar.insurance.billing.dto.PayoutResponse;
import de.hunar.insurance.shared.web.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

@Component
public class PayoutMapper {
    public PageResponse<PayoutResponse> toPageResponse(Page<Payout> page) {
        return PageResponse.of(page, page.getContent().stream().map(this::toResponse).toList());
    }

    public PayoutResponse toResponse(Payout payout) {
        return new PayoutResponse(payout.getId(), payout.getClaimId(), payout.getPolicyId(), payout.getAmount(),
                payout.getCurrency(), payout.getStatus());
    }
}
