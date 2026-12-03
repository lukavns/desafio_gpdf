package com.gpdf.catalog.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.client.ResourceAccessException;

import com.gpdf.catalog.client.ViaCepClient.ViaCepResponse;
import com.gpdf.catalog.entity.Product;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class OrderApiTests extends ApiTestSupport {

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    private String order(String items) {
        return "{\"items\": " + items + ", \"address\": " + manualAddress() + ", \"paymentMethod\": \"PIX\"}";
    }

    private MvcResult createOrder(String body) throws Exception {
        return mockMvc.perform(post("/api/orders").with(MARIA).contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn();
    }

    @Test
    void createsOrderWithBackendPricesAndUpdatesStock() throws Exception {
        Product cookie = createProduct("Cookie A", "8.50", 10);
        Product coffee = createProduct("Café A", "7.00", 5);

        String body = order("[{\"productId\": %d, \"quantity\": 2, \"price\": 0.01}, {\"productId\": %d, \"quantity\": 1}]"
                .formatted(cookie.getId(), coffee.getId()))
                .replace("{\"items\"", "{\"total\": 1, \"items\"");

        mockMvc.perform(post("/api/orders").with(MARIA).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(24.00))
                .andExpect(jsonPath("$.items", Matchers.hasSize(2)))
                .andExpect(jsonPath("$.customer").value("Maria Souza"));

        assertThat(stockOf(cookie)).isEqualTo(8);
        assertThat(stockOf(coffee)).isEqualTo(4);
    }

    @Test
    void insufficientStockRejectsWholeOrder() throws Exception {
        Product plenty = createProduct("Com estoque", "3.00", 10);
        Product scarce = createProduct("Sem estoque", "3.00", 1);

        MvcResult result = createOrder(order("[{\"productId\": %d, \"quantity\": 3}, {\"productId\": %d, \"quantity\": 2}]"
                .formatted(plenty.getId(), scarce.getId())));

        assertThat(result.getResponse().getStatus()).isEqualTo(409);
        assertThat(result.getResponse().getContentAsString()).contains("Sem estoque");
        assertThat(stockOf(plenty)).isEqualTo(10);
        assertThat(stockOf(scarce)).isEqualTo(1);
    }

    @Test
    void rejectsZeroQuantityAndUnknownProduct() throws Exception {
        Product product = createProduct("Produto B", "3.00", 10);

        mockMvc.perform(post("/api/orders").with(MARIA).contentType(MediaType.APPLICATION_JSON)
                        .content(order("[{\"productId\": %d, \"quantity\": 0}]".formatted(product.getId()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors['items[0].quantity']").exists());

        mockMvc.perform(post("/api/orders").with(MARIA).contentType(MediaType.APPLICATION_JSON)
                        .content(order("[{\"productId\": %d, \"quantity\": 1}, {\"productId\": 999999, \"quantity\": 1}]".formatted(product.getId()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", Matchers.containsString("999999")));

        mockMvc.perform(post("/api/orders").with(MARIA).contentType(MediaType.APPLICATION_JSON).content(order("[]")))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/orders").with(MARIA).contentType(MediaType.APPLICATION_JSON)
                        .content(order("[{\"productId\": %d, \"quantity\": 1}]".formatted(product.getId()))
                                .replace(", \"paymentMethod\": \"PIX\"", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.paymentMethod").exists());

        assertThat(stockOf(product)).isEqualTo(10);
    }

    @Test
    void onlyClientsCreateOrders() throws Exception {
        Product product = createProduct("Produto C", "3.00", 10);
        String body = order("[{\"productId\": %d, \"quantity\": 1}]".formatted(product.getId()));

        mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/orders").with(ADMIN).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void clientSeesOnlyOwnOrdersAndAdminSeesAll() throws Exception {
        Product product = createProduct("Produto D", "3.00", 10);
        MvcResult created = createOrder(order("[{\"productId\": %d, \"quantity\": 1}]".formatted(product.getId())));
        long orderId = jsonMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/orders/" + orderId).with(JOAO))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/orders").with(JOAO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", Matchers.not(Matchers.hasItem((int) orderId))));

        mockMvc.perform(get("/api/orders/" + orderId).with(MARIA))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/orders").with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", Matchers.hasItem((int) orderId)));
    }

    @Test
    void completesAddressFromCepAndFallsBackWhenServiceIsDown() throws Exception {
        Product product = createProduct("Produto E", "3.00", 10);
        String onlyCep = """
            {"items": [{"productId": %d, "quantity": 1}], "address": {"cep": "01001-000", "number": "100", "complement": "Apto 12"}, "paymentMethod": "CREDIT_CARD"}
            """.formatted(product.getId());

        when(viaCepClient.find("01001000")).thenReturn(
                new ViaCepResponse("01001-000", "Praça da Sé", "lado ímpar", "Sé", "São Paulo", "SP", null));

        mockMvc.perform(post("/api/orders").with(MARIA).contentType(MediaType.APPLICATION_JSON).content(onlyCep))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.address.street").value("Praça da Sé"))
                .andExpect(jsonPath("$.paymentMethod").value("CREDIT_CARD"))
                .andExpect(jsonPath("$.address.complement").value("Apto 12"));

        when(viaCepClient.find(anyString())).thenThrow(new ResourceAccessException("timeout"));

        mockMvc.perform(post("/api/orders").with(MARIA).contentType(MediaType.APPLICATION_JSON).content(onlyCep))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", Matchers.containsString("manualmente")));

        mockMvc.perform(post("/api/orders").with(MARIA).contentType(MediaType.APPLICATION_JSON)
                        .content(order("[{\"productId\": %d, \"quantity\": 1}]".formatted(product.getId()))))
                .andExpect(status().isCreated());

        assertThat(stockOf(product)).isEqualTo(8);
    }

    @Test
    void concurrentOrdersDoNotOversell() throws Exception {
        Product product = createProduct("Último lote", "10.00", 5);
        String body = order("[{\"productId\": %d, \"quantity\": 1}]".formatted(product.getId()));

        ExecutorService executor = Executors.newFixedThreadPool(10);
        List<Callable<Integer>> tasks = new ArrayList<>();

        for (int i = 0; i < 20; i++) {
            tasks.add(() -> createOrder(body).getResponse().getStatus());
        }

        List<Integer> statuses = new ArrayList<>();
        for (Future<Integer> future : executor.invokeAll(tasks)) {
            statuses.add(future.get());
        }
        executor.shutdown();

        assertThat(statuses).filteredOn(status -> status == 201).hasSize(5);
        assertThat(statuses).filteredOn(status -> status == 409).hasSize(15);
        assertThat(stockOf(product)).isZero();
    }

    @Test
    void totalIsStoredAsReturned() throws Exception {
        Product product = createProduct("Produto F", "19.99", 10);
        MvcResult created = createOrder(order("[{\"productId\": %d, \"quantity\": 3}]".formatted(product.getId())));

        JsonNode json = jsonMapper.readTree(created.getResponse().getContentAsString());

        assertThat(json.get("total").decimalValue()).isEqualByComparingTo("59.97");
        assertThat(json.get("items").get(0).get("unitPrice").decimalValue()).isEqualByComparingTo("19.99");
    }
}
