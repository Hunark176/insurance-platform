package de.hunar.insurance.product.controller;

import de.hunar.insurance.product.application.ProductService;
import de.hunar.insurance.product.dto.CreateProductRequest;
import de.hunar.insurance.product.dto.ProductResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Exposes public product catalog reads and creation.
 */
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {
    private final ProductService service;
    /**
     * Lists all products in the catalog.
     *
     * @return all product responses
     */
    @GetMapping
    public List<ProductResponse> findAll() { return service.findAll(); }
    /**
     * Creates a product from validated product details.
     *
     * @param request product details
     * @return the created product
     */
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "basicAuth")
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@Valid @RequestBody CreateProductRequest request) { return service.create(request); }
    /**
     * Retrieves a product by identifier.
     *
     * @param id product identifier
     * @return the product details
     */
    @GetMapping("/{id}")
    public ProductResponse findById(@PathVariable UUID id) {
        var p = service.findById(id);
        return new ProductResponse(p.id(), p.code(), p.name(), p.coverageLimit(), p.premium(), p.active(),
                p.annualAggregateFactor());
    }
}
