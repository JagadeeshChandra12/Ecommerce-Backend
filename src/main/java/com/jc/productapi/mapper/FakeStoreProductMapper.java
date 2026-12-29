package com.jc.productapi.mapper;

import com.jc.productapi.dto.FakeStoreProductDto;
import com.jc.productapi.model.Product;
import org.springframework.stereotype.Component;

@Component
public class FakeStoreProductMapper {

    public Product toNewProduct(FakeStoreProductDto source) {
        Product product = new Product();
        product.setQuantity(0);
        copyExternalFields(source, product);
        return product;
    }

    public void updateExternalFields(FakeStoreProductDto source, Product target) {
        copyExternalFields(source, target);
    }

    private void copyExternalFields(FakeStoreProductDto source, Product target) {
        target.setExternalId(source.id());
        target.setName(source.title());
        target.setPrice(source.price());
        target.setDescription(source.description());
        target.setCategory(source.category());
        target.setImage(source.image());
        target.setRatingRate(source.rating() == null ? null : source.rating().rate());
        target.setRatingCount(source.rating() == null ? null : source.rating().count());
    }
}
