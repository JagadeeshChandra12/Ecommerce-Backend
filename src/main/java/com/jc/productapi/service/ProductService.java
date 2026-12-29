package com.jc.productapi.service;

import com.jc.productapi.dto.FakeStoreProductDto;
import com.jc.productapi.dto.ProductImportSummary;
import com.jc.productapi.exception.InvalidRequestException;
import com.jc.productapi.exception.ProductNotFoundException;
import com.jc.productapi.mapper.FakeStoreProductMapper;
import com.jc.productapi.model.Product;
import com.jc.productapi.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class ProductService {

    private final ProductRepository repository;
    private final FakeStoreProductMapper mapper;

    public ProductService(ProductRepository repository, FakeStoreProductMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Transactional
    public Product create(Product product) {
        product.setId(null);
        return repository.save(product);
    }

    @Transactional(readOnly = true)
    public List<Product> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Page<Product> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Product findById(Long id) {
        return repository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
    }

    @Transactional
    public Product update(Long id, Product updatedProduct) {
        Product product = repository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
        product.setName(updatedProduct.getName());
        product.setPrice(updatedProduct.getPrice());
        product.setQuantity(updatedProduct.getQuantity());

        if (updatedProduct.getCategory() != null) {
            product.setCategory(updatedProduct.getCategory());
        }
        if (updatedProduct.getExternalId() != null) {
            product.setExternalId(updatedProduct.getExternalId());
        }
        if (updatedProduct.getDescription() != null) {
            product.setDescription(updatedProduct.getDescription());
        }
        if (updatedProduct.getImage() != null) {
            product.setImage(updatedProduct.getImage());
        }
        if (updatedProduct.getRatingRate() != null) {
            product.setRatingRate(updatedProduct.getRatingRate());
        }
        if (updatedProduct.getRatingCount() != null) {
            product.setRatingCount(updatedProduct.getRatingCount());
        }
        return repository.save(product);
    }

    @Transactional
    public void delete(Long id) {
        Product product = repository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
        repository.delete(product);
    }

    @Transactional(readOnly = true)
    public Page<Product> searchByName(String name, Pageable pageable) {
        requireText(name, "Search name must not be blank");
        return repository.findByNameContainingIgnoreCase(name.trim(), pageable);
    }

    @Transactional(readOnly = true)
    public Page<Product> findByCategory(String category, Pageable pageable) {
        requireText(category, "Category must not be blank");
        return repository.findByCategoryIgnoreCase(category.trim(), pageable);
    }

    @Transactional(readOnly = true)
    public Page<Product> findByPriceRange(BigDecimal minimum, BigDecimal maximum, Pageable pageable) {
        if (minimum == null || maximum == null) {
            throw new InvalidRequestException("Both min and max prices are required");
        }
        if (minimum.signum() < 0) {
            throw new InvalidRequestException("Minimum price must not be negative");
        }
        if (maximum.compareTo(minimum) < 0) {
            throw new InvalidRequestException("Maximum price must be greater than or equal to minimum price");
        }
        return repository.findByPriceBetween(minimum, maximum, pageable);
    }

    @Transactional
    public ProductImportSummary persistImportedProducts(List<FakeStoreProductDto> externalProducts) {
        int created = 0;
        int updated = 0;
        int failed = 0;
        List<String> errors = new ArrayList<>();

        for (int index = 0; index < externalProducts.size(); index++) {
            FakeStoreProductDto externalProduct = externalProducts.get(index);
            String validationError = validateExternalProduct(externalProduct);
            if (validationError != null) {
                failed++;
                errors.add("Item " + (index + 1) + ": " + validationError);
                continue;
            }

            Optional<Product> existing = repository.findByExternalId(externalProduct.id());
            if (existing.isPresent()) {
                Product product = existing.get();
                mapper.updateExternalFields(externalProduct, product);
                repository.save(product);
                updated++;
            } else {
                repository.save(mapper.toNewProduct(externalProduct));
                created++;
            }
        }

        return new ProductImportSummary(externalProducts.size(), created, updated, failed, List.copyOf(errors));
    }

    private void requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new InvalidRequestException(message);
        }
    }

    private String validateExternalProduct(FakeStoreProductDto product) {
        if (product == null) {
            return "Product data is missing";
        }
        if (product.id() == null || product.id() <= 0) {
            return "External ID must be a positive number";
        }
        if (product.title() == null || product.title().isBlank()) {
            return "Title must not be blank";
        }
        if (product.price() == null || product.price().signum() <= 0) {
            return "Price must be present and greater than zero";
        }
        if (product.rating() != null) {
            BigDecimal rate = product.rating().rate();
            if (rate != null && (rate.signum() < 0 || rate.compareTo(new BigDecimal("5")) > 0)) {
                return "Rating rate must be between 0 and 5";
            }
            Integer count = product.rating().count();
            if (count != null && count < 0) {
                return "Rating count must not be negative";
            }
        }
        return null;
    }
}
