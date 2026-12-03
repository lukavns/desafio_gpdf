package com.gpdf.catalog.service;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

import com.gpdf.catalog.client.ViaCepClient;
import com.gpdf.catalog.client.ViaCepClient.ViaCepResponse;
import com.gpdf.catalog.dto.response.CepResponseDto;
import com.gpdf.catalog.exception.BadRequestException;
import com.gpdf.catalog.exception.ResourceNotFoundException;
import com.gpdf.catalog.exception.ServiceUnavailableException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class CepService {

    private final ViaCepClient viaCepClient;

    public static String normalize(String cep) {
        String digits = cep == null ? "" : cep.replaceAll("\\D", "");

        if (digits.length() != 8) {
            throw new BadRequestException("CEP deve ter 8 dígitos");
        }

        return digits;
    }

    public CepResponseDto find(String cep) {
        String digits = normalize(cep);
        ViaCepResponse response;

        try {
            response = viaCepClient.find(digits);
        } catch (RestClientException ex) {
            log.warn("CEP lookup failed for {}: {}", digits, ex.getMessage());
            throw new ServiceUnavailableException("Serviço de CEP indisponível no momento. Preencha o endereço manualmente.");
        }

        if (response == null || Boolean.TRUE.equals(response.erro())) {
            throw new ResourceNotFoundException("CEP não encontrado. Preencha o endereço manualmente.");
        }

        return new CepResponseDto(
                digits,
                response.logradouro(),
                response.complemento(),
                response.bairro(),
                response.localidade(),
                response.uf()
        );
    }
}
