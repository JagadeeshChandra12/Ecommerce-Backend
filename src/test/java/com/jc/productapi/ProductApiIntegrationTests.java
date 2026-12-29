package com.jc.productapi;

import com.jc.productapi.client.FakeStoreClient;
import com.jc.productapi.dto.FakeStoreProductDto;
import com.jc.productapi.exception.ExternalProductApiException;
import com.jc.productapi.model.Product;
import com.jc.productapi.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:productapi-tests;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class ProductApiIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductRepository productRepository;

    @MockitoBean
    private FakeStoreClient fakeStoreClient;

    @BeforeEach
    void cleanDatabaseAndMock() {
        productRepository.deleteAll();
        reset(fakeStoreClient);
    }

    @Test
    void crudEndpointsKeepNameContractAndReturnExpectedStatuses() throws Exception {
        mockMvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Wireless Mouse",
                                  "description": "Wireless",
                                  "category": "Accessories",
                                  "image": "https://example.test/mouse.png",
                                  "price": 24.99,
                                  "ratingRate": 4.5,
                                  "ratingCount": 12,
                                  "quantity": 15
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Wireless Mouse"))
                .andExpect(jsonPath("$.price").value(24.99))
                .andExpect(jsonPath("$.quantity").value(15))
                .andExpect(jsonPath("$.ratingRate").value(4.5));

        Product saved = productRepository.findAll().get(0);
        mockMvc.perform(get("/products/{id}", saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Wireless"));
        mockMvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/products")
                        .param("page", "0")
                        .param("size", "1")
                        .param("sortBy", "price")
                        .param("direction", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Wireless Mouse"));

        mockMvc.perform(put("/products/{id}", saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Updated Mouse",
                                  "category": "Accessories",
                                  "price": 27.50,
                                  "quantity": 20,
                                  "description": "Updated description",
                                  "image": "https://example.test/updated.png",
                                  "ratingRate": 5.0,
                                  "ratingCount": 20
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Mouse"))
                .andExpect(jsonPath("$.description").value("Updated description"))
                .andExpect(jsonPath("$.price").value(27.5))
                .andExpect(jsonPath("$.quantity").value(20));

        mockMvc.perform(put("/products/{id}", saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Updated Mouse",
                                  "price": 27.50,
                                  "quantity": 20
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category").value("Accessories"))
                .andExpect(jsonPath("$.description").value("Updated description"))
                .andExpect(jsonPath("$.ratingRate").value(5.0));

        mockMvc.perform(delete("/products/{id}", saved.getId()))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/products/{id}", saved.getId()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Product with ID " + saved.getId() + " was not found"));
        mockMvc.perform(delete("/products/-1"))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsInvalidInputAndReturnsNotFoundForMissingUpdate() throws Exception {
        mockMvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": " ",
                                  "price": -1,
                                  "quantity": -1,
                                  "ratingRate": 5.01
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());

        mockMvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Zero Price",
                                  "price": 0,
                                  "quantity": 0
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("price: Price must be greater than zero"));

        mockMvc.perform(put("/products/99999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Missing",
                                  "price": 10,
                                  "quantity": 1
                                }
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void reportsDuplicateExternalIdsAsConflicts() throws Exception {
        String request = """
                {
                  "name": "External Product",
                  "externalId": 501,
                  "price": 10,
                  "quantity": 0
                }
                """;
        mockMvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("The request conflicts with existing product data"));
    }

    @Test
    void searchesFiltersPaginatesAndSortsInTheRepository() throws Exception {
        saveProduct("Phone Mini", "Electronics", "20.00", 3);
        saveProduct("Phone Pro", "electronics", "30.00", 5);
        saveProduct("Desk Lamp", "Home", "100.00", 7);

        mockMvc.perform(get("/products")
                        .param("page", "0")
                        .param("size", "1")
                        .param("sortBy", "price")
                        .param("direction", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Desk Lamp"));

        mockMvc.perform(get("/products/search")
                        .param("name", "PHONE")
                        .param("page", "0")
                        .param("size", "1")
                        .param("sortBy", "price")
                        .param("direction", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Phone Pro"));

        mockMvc.perform(get("/products/category/ELECTRONICS")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(get("/products/price-range")
                        .param("min", "20")
                        .param("max", "30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(get("/products/price-range").param("min", "-1").param("max", "30"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsInvalidRangePaginationAndSortFields() throws Exception {
        mockMvc.perform(get("/products/price-range").param("min", "20").param("max", "10"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/products/search").param("name", "phone").param("page", "-1"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/products/search").param("name", "phone").param("sortBy", "notAField"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unsupported sort field: notAField"));
        mockMvc.perform(get("/products/price-range").param("min", "5"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void importsAndReimportsProductsWithoutChangingLocalQuantity() throws Exception {
        Product locallyManaged = saveProduct("Local Product", "Local", "3.00", 9);
        FakeStoreProductDto first = externalProduct(101L, "Imported Phone", "12.99", "4.2", 55);
        FakeStoreProductDto second = externalProduct(102L, "Imported Watch", "29.99", "4.8", 80);
        when(fakeStoreClient.fetchProducts()).thenReturn(List.of(first, second));

        mockMvc.perform(post("/products/import"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.received").value(2))
                .andExpect(jsonPath("$.created").value(2))
                .andExpect(jsonPath("$.updated").value(0))
                .andExpect(jsonPath("$.failed").value(0));

        Product importedPhone = productRepository.findByExternalId(101L).orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals("Imported Phone", importedPhone.getName());
        org.junit.jupiter.api.Assertions.assertEquals(0, importedPhone.getQuantity());
        org.junit.jupiter.api.Assertions.assertEquals("External description", importedPhone.getDescription());
        org.junit.jupiter.api.Assertions.assertEquals("Electronics", importedPhone.getCategory());
        org.junit.jupiter.api.Assertions.assertEquals("https://example.test/product.png", importedPhone.getImage());
        org.junit.jupiter.api.Assertions.assertEquals(
                0, importedPhone.getPrice().compareTo(new BigDecimal("12.99")));
        org.junit.jupiter.api.Assertions.assertEquals(55, importedPhone.getRatingCount());
        importedPhone.setQuantity(14);
        productRepository.save(importedPhone);

        FakeStoreProductDto updatedPhone = externalProduct(101L, "Updated Phone", "15.49", "4.6", 60);
        when(fakeStoreClient.fetchProducts()).thenReturn(List.of(updatedPhone, second));

        mockMvc.perform(post("/products/import"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(0))
                .andExpect(jsonPath("$.updated").value(2))
                .andExpect(jsonPath("$.failed").value(0));

        Product updated = productRepository.findByExternalId(101L).orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals("Updated Phone", updated.getName());
        org.junit.jupiter.api.Assertions.assertEquals(14, updated.getQuantity());
        org.junit.jupiter.api.Assertions.assertEquals(3, productRepository.count());
        org.junit.jupiter.api.Assertions.assertTrue(productRepository.existsById(locallyManaged.getId()));
        org.junit.jupiter.api.Assertions.assertEquals(
                0, updated.getRatingRate().compareTo(new BigDecimal("4.6")));
    }

    @Test
    void reportsInvalidExternalItemsAndFailsClearlyWhenExternalApiIsUnavailable() throws Exception {
        when(fakeStoreClient.fetchProducts()).thenReturn(List.of(
                externalProduct(201L, "Valid Item", "10.00", "4.0", 3),
                new FakeStoreProductDto(202L, " ", BigDecimal.TEN, "bad title", "Misc", null, null),
                externalProduct(203L, "Zero Price", "0.00", "4.0", 1)));

        mockMvc.perform(post("/products/import"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(1))
                .andExpect(jsonPath("$.failed").value(2))
                .andExpect(jsonPath("$.errors.length()").value(2));

        productRepository.deleteAll();
        when(fakeStoreClient.fetchProducts()).thenThrow(new ExternalProductApiException("Fake Store API request failed"));

        mockMvc.perform(post("/products/import"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.message").value("Fake Store API request failed"));
        org.junit.jupiter.api.Assertions.assertEquals(0, productRepository.count());
    }

    private Product saveProduct(String name, String category, String price, int quantity) {
        Product product = new Product();
        product.setName(name);
        product.setCategory(category);
        product.setPrice(new BigDecimal(price));
        product.setQuantity(quantity);
        return productRepository.save(product);
    }

    private FakeStoreProductDto externalProduct(
            Long id, String title, String price, String rating, int ratingCount) {
        return new FakeStoreProductDto(
                id,
                title,
                new BigDecimal(price),
                "External description",
                "Electronics",
                "https://example.test/product.png",
                new FakeStoreProductDto.Rating(new BigDecimal(rating), ratingCount));
    }
}
