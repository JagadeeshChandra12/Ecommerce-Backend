package com.jc.productapi.client;

import com.jc.productapi.dto.FakeStoreProductDto;
import com.jc.productapi.exception.ExternalProductApiException;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;

@Component
public class FakeStoreClient {

    private final RestClient restClient;

    public FakeStoreClient(RestClient fakeStoreRestClient) {
        this.restClient = fakeStoreRestClient;
    }

    public List<FakeStoreProductDto> fetchProducts() {
        try {
            List<FakeStoreProductDto> products = restClient.get()
                    .uri("/products")
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<FakeStoreProductDto>>() {
                    });
            if (products == null) {
                throw new ExternalProductApiException("Fake Store API returned an empty response body");
            }
            return products;
        } catch (RestClientException exception) {
            throw new ExternalProductApiException("Fake Store API request failed", exception);
        }
    }
}
