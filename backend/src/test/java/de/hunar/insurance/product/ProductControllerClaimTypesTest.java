package de.hunar.insurance.product;

import de.hunar.insurance.product.application.ProductService;
import de.hunar.insurance.product.controller.ProductController;
import de.hunar.insurance.product.domain.Product;
import de.hunar.insurance.product.mapper.ProductMapper;
import de.hunar.insurance.shared.domain.ClaimType;
import de.hunar.insurance.shared.security.SecurityConfig;
import de.hunar.insurance.shared.web.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.EnumSet;

import de.hunar.insurance.product.application.CreateProductCommand;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The claim types are a required part of creating a product and are returned by the API. */
@WebMvcTest(ProductController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class, ProductMapper.class})
class ProductControllerClaimTypesTest {
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private ProductService productService;

    private static String body(String claimTypes) {
        return """
                {"code": "P-1", "name": "Product", "coverageLimit": 1000.00, "premium": 10.00%s}
                """.formatted(claimTypes);
    }

    @Test
    void createsAProductWithItsClaimTypesAndReturnsThemInDeclarationOrder() throws Exception {
        when(productService.create(any())).thenAnswer(invocation -> {
            CreateProductCommand command = invocation.getArgument(0);
            return new Product(command.code(), command.name(), command.coverageLimit(), command.premium(),
                    command.annualAggregateFactor(), command.claimTypes());
        });

        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                        .content(body(", \"claimTypes\": [\"LIABILITY\", \"AUTO\"]"))
                        .with(httpBasic("admin", "admin")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.claimTypes[0]").value("AUTO"))
                .andExpect(jsonPath("$.claimTypes[1]").value("LIABILITY"))
                .andExpect(jsonPath("$.claimTypes.length()").value(2));

        ArgumentCaptor<CreateProductCommand> command = ArgumentCaptor.forClass(CreateProductCommand.class);
        verify(productService).create(command.capture());
        assertThat(command.getValue().claimTypes()).isEqualTo(EnumSet.of(ClaimType.AUTO, ClaimType.LIABILITY));
    }

    @Test
    void rejectsAProductWithoutClaimTypes() throws Exception {
        for (String claimTypes : new String[] {"", ", \"claimTypes\": []", ", \"claimTypes\": null"}) {
            mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                            .content(body(claimTypes)).with(httpBasic("admin", "admin")))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(productService);
    }

    @Test
    void rejectsAnUnknownClaimType() throws Exception {
        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                        .content(body(", \"claimTypes\": [\"BOAT\"]")).with(httpBasic("admin", "admin")))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(productService);
    }

    @Test
    void onlyAnAdminMayCreateProducts() throws Exception {
        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                        .content(body(", \"claimTypes\": [\"AUTO\"]")).with(httpBasic("clerk", "clerk")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(productService);
    }
}
