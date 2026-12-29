package com.jc.productapi.dto;

import java.math.BigDecimal;

public record FakeStoreProductDto(
        Long id,
        String title,
        BigDecimal price,
        String description,
        String category,
        String image,
        Rating rating) {

    public record Rating(BigDecimal rate, Integer count) {
    }
}
