package com.gpdf.catalog.api;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;

import com.gpdf.catalog.client.ViaCepClient.ViaCepResponse;

class CepApiTests extends ApiTestSupport {

    @Test
    void returnsAddressForValidCep() throws Exception {
        when(viaCepClient.find("57020000")).thenReturn(
                new ViaCepResponse("57020-000", "Rua do Comércio", "", "Centro", "Maceió", "AL", null));

        mockMvc.perform(get("/api/addresses/cep/57020-000").with(MARIA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cep").value("57020000"))
                .andExpect(jsonPath("$.city").value("Maceió"));
    }

    @Test
    void returnsNotFoundForUnknownCep() throws Exception {
        when(viaCepClient.find("99999999")).thenReturn(
                new ViaCepResponse(null, null, null, null, null, null, true));

        mockMvc.perform(get("/api/addresses/cep/99999999").with(MARIA))
                .andExpect(status().isNotFound());
    }

    @Test
    void returnsServiceUnavailableWhenProviderFails() throws Exception {
        when(viaCepClient.find("01001000")).thenThrow(new ResourceAccessException("Connection refused"));

        mockMvc.perform(get("/api/addresses/cep/01001000").with(MARIA))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void rejectsMalformedCep() throws Exception {
        mockMvc.perform(get("/api/addresses/cep/123").with(MARIA))
                .andExpect(status().isBadRequest());
    }

    @Test
    void requiresLogin() throws Exception {
        mockMvc.perform(get("/api/addresses/cep/01001000"))
                .andExpect(status().isUnauthorized());
    }
}
