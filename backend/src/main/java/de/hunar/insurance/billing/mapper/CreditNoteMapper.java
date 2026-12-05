package de.hunar.insurance.billing.mapper;

import de.hunar.insurance.billing.domain.CreditNote;
import de.hunar.insurance.billing.dto.CreditNoteResponse;
import de.hunar.insurance.shared.web.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

@Component
public class CreditNoteMapper {
    public PageResponse<CreditNoteResponse> toPageResponse(Page<CreditNote> page) {
        return PageResponse.of(page, page.getContent().stream().map(this::toResponse).toList());
    }

    public CreditNoteResponse toResponse(CreditNote note) {
        return new CreditNoteResponse(note.getId(), note.getPolicyId(), note.getCustomerId(), note.getAmount(),
                note.getCurrency(), note.getCreditedDays(), note.getTermDays(), note.getCreatedAt());
    }
}
