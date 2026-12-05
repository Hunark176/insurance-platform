package de.hunar.insurance.product.controller;

import de.hunar.insurance.product.application.ProductService;
import de.hunar.insurance.product.dto.CreateProductRequest;
import de.hunar.insurance.product.dto.ProductResponse;
import de.hunar.insurance.product.mapper.ProductMapper;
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
    private final ProductMapper mapper;
    /**
     * Lists all products in the catalog.
     *
     * @return all product responses
     */
    @GetMapping
    public List<ProductResponse> findAll() { return service.findAll().stream().map(mapper::toResponse).toList(); }
    /**
     * Creates a product from validated product details.
     *
     * @param request product details
     * @return the created product
     */
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "basicAuth")
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@Valid @RequestBody CreateProductRequest request) { return mapper.toResponse(service.create(mapper.toCommand(request))); }
    /**
     * Retrieves a product by identifier.
     *
     * @param id product identifier
     * @return the product details
     */
    @GetMapping("/{id}")
    public ProductResponse findById(@PathVariable UUID id) {
        return mapper.toResponse(service.findById(id));
    }
}
