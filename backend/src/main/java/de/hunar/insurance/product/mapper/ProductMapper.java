package de.hunar.insurance.product.mapper;

import de.hunar.insurance.product.ProductSummary;
import de.hunar.insurance.product.application.CreateProductCommand;
import de.hunar.insurance.product.domain.Product;
import de.hunar.insurance.product.dto.CreateProductRequest;
import de.hunar.insurance.product.dto.ProductResponse;
import org.springframework.stereotype.Component;

@Component
public class ProductMapper {
    public ProductResponse toResponse(Product p) {
        return new ProductResponse(p.getId(), p.getCode(), p.getName(), p.getCoverageLimit(), p.getPremium(), p.isActive(),
                p.getAnnualAggregateFactor());
    }
    public CreateProductCommand toCommand(CreateProductRequest request) {
        return new CreateProductCommand(request.code(), request.name(), request.coverageLimit(), request.premium(),
                request.annualAggregateFactor());
    }

    public ProductResponse toResponse(ProductSummary p) {
        return new ProductResponse(p.id(), p.code(), p.name(), p.coverageLimit(), p.premium(), p.active(),
                p.annualAggregateFactor());
    }
}
