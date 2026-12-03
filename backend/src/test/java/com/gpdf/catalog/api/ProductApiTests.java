package com.gpdf.catalog.api;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.gpdf.catalog.entity.Product;

class ProductApiTests extends ApiTestSupport {

    private static final String NEW_PRODUCT = """
        {"name": "Cookie de aveia", "description": "Com passas", "price": 9.90, "stock": 12}
        """;

    @Test
    void catalogIsPublicAndHidesInactiveProducts() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", Matchers.hasItem("Cookie de chocolate")))
                .andExpect(jsonPath("$[*].name", Matchers.not(Matchers.hasItem("Torta de limão"))));
    }

    @Test
    void anonymousCannotCreateProduct() throws Exception {
        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(NEW_PRODUCT))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void clientCannotCreateProduct() throws Exception {
        mockMvc.perform(post("/api/products").with(MARIA).contentType(MediaType.APPLICATION_JSON).content(NEW_PRODUCT))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void wrongPasswordReturnsUnauthorizedWithoutBrowserChallenge() throws Exception {
        mockMvc.perform(get("/api/auth/me").with(httpBasic("maria", "errada")))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist("WWW-Authenticate"));
    }

    @Test
    void adminCreatesAndUpdatesProduct() throws Exception {
        mockMvc.perform(post("/api/products").with(ADMIN).contentType(MediaType.APPLICATION_JSON).content(NEW_PRODUCT))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.active").value(true));

        Product product = createProduct("Produto para editar", "5.00", 1);

        mockMvc.perform(put("/api/products/" + product.getId()).with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"name": "Produto editado", "price": 6.50, "stock": 4, "active": false}
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Produto editado"))
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(get("/api/products/" + product.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidProductReturnsFieldErrors() throws Exception {
        mockMvc.perform(post("/api/products").with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"name": "", "price": -1, "stock": -3}
                            """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.price").exists())
                .andExpect(jsonPath("$.fieldErrors.stock").exists());
    }
}
