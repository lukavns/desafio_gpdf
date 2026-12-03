package com.gpdf.catalog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AddressDto(
    @NotBlank(message = "Informe o CEP")
    @Pattern(regexp = "\\d{5}-?\\d{3}", message = "CEP deve ter 8 dígitos")
    String cep,

    @Size(max = 160, message = "Rua muito longa")
    String street,

    @NotBlank(message = "Informe o número")
    @Size(max = 20, message = "Número muito longo")
    String number,

    @Size(max = 80, message = "Complemento muito longo")
    String complement,

    @Size(max = 120, message = "Bairro muito longo")
    String neighborhood,

    @Size(max = 120, message = "Cidade muito longa")
    String city,

    @Pattern(regexp = "([A-Za-z]{2})?", message = "UF deve ter 2 letras")
    String state
) {}
