package com.example.ecommerce.common.api;

import com.example.ecommerce.common.exception.ApiException;
import com.example.ecommerce.common.exception.GlobalExceptionHandler;
import com.example.ecommerce.order.dto.CheckoutRequest;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.Valid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ApiContractTest {
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new TestController())
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    @Test
    void successAndBusinessErrorUseTheEnvelope() throws Exception {
        mvc.perform(get(ApiPaths.V1 + "/test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.data").value("value"))
                .andExpect(jsonPath("$.timestamp").isString());
        mvc.perform(get(ApiPaths.V1 + "/test/stock"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"))
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    void invalidAndMalformedBodiesReturnBadRequest() throws Exception {
        mvc.perform(post(ApiPaths.V1 + "/test").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mvc.perform(post(ApiPaths.V1 + "/test").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void mapsHttpErrorsToTheirStandardStatuses() throws Exception {
        mvc.perform(get(ApiPaths.V1 + "/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(ApiPaths.V1 + "/test"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
        mvc.perform(post(ApiPaths.V1 + "/test").contentType(MediaType.TEXT_PLAIN).content("text"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
    }

    @Test
    void pageMetadataAndLimitsAreStable() {
        var page = PageResponse.from(new PageImpl<>(List.of("a", "b"), PageRequest.of(1, 2), 5));
        assertEquals(1, page.page());
        assertEquals(2, page.size());
        assertEquals(5, page.totalElements());
        assertEquals(3, page.totalPages());
        assertEquals(0, PageParameters.of(0, 20).getPageNumber());
        assertThrows(ApiException.class, () -> PageParameters.of(-1, 20));
        assertThrows(ApiException.class, () -> PageParameters.of(0, 101));
    }

    @RestController
    static class TestController {
        @GetMapping(ApiPaths.V1 + "/test")
        ApiResponse<String> getValue() {
            return ApiResponse.success("value");
        }

        @GetMapping(ApiPaths.V1 + "/test/stock")
        void stock() {
            throw new ApiException(HttpStatus.CONFLICT, "INSUFFICIENT_STOCK", "Product is out of stock");
        }

        @PostMapping(ApiPaths.V1 + "/test")
        ApiResponse<Void> checkout(@Valid @RequestBody CheckoutRequest request) {
            return ApiResponse.success(null);
        }
    }
}
