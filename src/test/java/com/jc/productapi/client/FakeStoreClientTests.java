package com.jc.productapi.client;

import com.jc.productapi.dto.FakeStoreProductDto;
import com.jc.productapi.exception.ExternalProductApiException;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class FakeStoreClientTests {

    @Test
    void readsExternalProductsAndNestedRating() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://fakestoreapi.com");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://fakestoreapi.com/products"))
                .andRespond(withSuccess("""
                        [{
                          "id": 1,
                          "title": "Sample",
                          "price": 19.99,
                          "description": "Description",
                          "category": "electronics",
                          "image": "https://example.test/image.png",
                          "rating": {"rate": 4.5, "count": 20}
                        }]
                        """, MediaType.APPLICATION_JSON));

        List<FakeStoreProductDto> products = new FakeStoreClient(builder.build()).fetchProducts();

        assertEquals(1, products.size());
        assertEquals("Sample", products.get(0).title());
        assertEquals("4.5", products.get(0).rating().rate().toPlainString());
        assertEquals(20, products.get(0).rating().count());
        server.verify();
    }

    @Test
    void turnsHttpErrorsMalformedJsonAndEmptyBodiesIntoExplicitFailures() {
        assertClientFailure(withServerError());
        assertClientFailure(withSuccess("{", MediaType.APPLICATION_JSON));
        assertClientFailure(withSuccess("", MediaType.APPLICATION_JSON));
    }

    private void assertClientFailure(
            org.springframework.test.web.client.ResponseCreator responseCreator) {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://fakestoreapi.com");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://fakestoreapi.com/products")).andRespond(responseCreator);

        assertThrows(ExternalProductApiException.class, () -> new FakeStoreClient(builder.build()).fetchProducts());
        server.verify();
    }
}
