package com.jc.productapi.service;

import com.jc.productapi.client.FakeStoreClient;
import com.jc.productapi.dto.FakeStoreProductDto;
import com.jc.productapi.dto.ProductImportSummary;
import com.jc.productapi.exception.ExternalProductApiException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProductImportService {

    private final FakeStoreClient fakeStoreClient;
    private final ProductService productService;

    public ProductImportService(FakeStoreClient fakeStoreClient, ProductService productService) {
        this.fakeStoreClient = fakeStoreClient;
        this.productService = productService;
    }

    public ProductImportSummary importProducts() {
        List<FakeStoreProductDto> products = fakeStoreClient.fetchProducts();
        if (products == null) {
            throw new ExternalProductApiException("Fake Store API returned no product data");
        }
        return productService.persistImportedProducts(products);
    }
}
