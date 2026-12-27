package de.hunar.insurance.product.mapper;

import de.hunar.insurance.product.ProductSummary;
import de.hunar.insurance.product.application.CreateProductCommand;
import de.hunar.insurance.product.domain.Product;
import de.hunar.insurance.product.dto.CreateProductRequest;
import de.hunar.insurance.product.dto.ProductResponse;
import de.hunar.insurance.shared.domain.ClaimType;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;

@Component
public class ProductMapper {
    public ProductResponse toResponse(Product p) {
        return new ProductResponse(p.getId(), p.getCode(), p.getName(), p.getCoverageLimit(), p.getPremium(), p.isActive(),
                p.getAnnualAggregateFactor(), sorted(p.getClaimTypes()));
    }
    public CreateProductCommand toCommand(CreateProductRequest request) {
        return new CreateProductCommand(request.code(), request.name(), request.coverageLimit(), request.premium(),
                request.annualAggregateFactor(), request.claimTypes());
    }

    public ProductResponse toResponse(ProductSummary p) {
        return new ProductResponse(p.id(), p.code(), p.name(), p.coverageLimit(), p.premium(), p.active(),
                p.annualAggregateFactor(), sorted(p.claimTypes()));
    }

    /** Stable order for the API: the declaration order of the enum. */
    private static List<ClaimType> sorted(Collection<ClaimType> claimTypes) {
        return claimTypes.stream().sorted().toList();
    }
}
