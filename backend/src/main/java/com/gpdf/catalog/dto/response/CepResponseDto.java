package com.gpdf.catalog.dto.response;

public record CepResponseDto(
    String cep,
    String street,
    String complement,
    String neighborhood,
    String city,
    String state
) {}
