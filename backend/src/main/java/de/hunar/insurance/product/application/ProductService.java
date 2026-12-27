package de.hunar.insurance.product.application;

import de.hunar.insurance.audit.AuditTrailApi;
import de.hunar.insurance.product.ProductApi;
import de.hunar.insurance.product.ProductSummary;
import de.hunar.insurance.product.domain.Product;
import de.hunar.insurance.product.domain.ProductRepository;
import de.hunar.insurance.shared.web.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Implements product catalog use cases and supplies product summaries to other modules.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ProductService implements ProductApi {
    private final ProductRepository repository;
    private final AuditTrailApi auditTrail;

    /**
     * Creates a product, records the creation, and returns its API representation.
     *
     * @param command validated product details and terms
     * @return the newly created product
     */
    @Transactional
    public Product create(CreateProductCommand command) {
        Product product = repository.save(new Product(command.code(), command.name(), command.coverageLimit(), command.premium(),
                command.annualAggregateFactor(), command.claimTypes()));
        auditTrail.record("CREATED", "PRODUCT", product.getId().toString(),
                "product created", auditTrail.captureContext());
        log.info("Product created: productId={}", product.getId());
        return product;
    }
    /**
     * Lists all products.
     *
     * @return all products
     */
    @Transactional(readOnly = true)
    public List<Product> findAll() { return repository.findAll(); }
    /**
     * Retrieves product details for the product-module API.
     *
     * @param id product identifier
     * @return product summary
     * @throws ResourceNotFoundException if the product does not exist
     */
    @Override
    @Transactional(readOnly = true)
    public ProductSummary findById(UUID id) {
        return summary(repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Product", id)));
    }

    /**
     * Resolves several products with one {@code IN} query.
     *
     * @param ids product identifiers; duplicates are ignored
     * @return summaries for the products found
     */
    @Override
    @Transactional(readOnly = true)
    public List<ProductSummary> findByIds(Collection<UUID> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return repository.findAllById(new HashSet<>(ids)).stream().map(ProductService::summary).toList();
    }
    /**
     * Checks whether a product exists.
     *
     * @param id product identifier
     * @return whether the product exists
     */
    @Override
    @Transactional(readOnly = true)
    public boolean exists(UUID id) { return repository.existsById(id); }

    private static ProductSummary summary(Product product) {
        return new ProductSummary(product.getId(), product.getCode(), product.getName(), product.getCoverageLimit(),
                product.getPremium(), product.isActive(), product.getAnnualAggregateFactor(),
                Set.copyOf(product.getClaimTypes()));
    }
}
