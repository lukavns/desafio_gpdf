package com.gpdf.catalog.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record OrderItemDto(
    @NotNull(message = "Informe o produto")
    Long productId,

    @NotNull(message = "Informe a quantidade")
    @Positive(message = "A quantidade deve ser maior que zero")
    @Max(value = 1000, message = "Quantidade máxima por item é 1000")
    Integer quantity
) {}
