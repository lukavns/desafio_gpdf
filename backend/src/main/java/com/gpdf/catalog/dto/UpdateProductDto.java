package com.gpdf.catalog.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record UpdateProductDto(
    @NotBlank(message = "Informe o nome")
    @Size(max = 120, message = "O nome deve ter até 120 caracteres")
    String name,

    @Size(max = 2000, message = "A descrição deve ter até 2000 caracteres")
    String description,

    @NotNull(message = "Informe o preço")
    @DecimalMin(value = "0.00", message = "O preço não pode ser negativo")
    @Digits(integer = 8, fraction = 2, message = "Preço inválido")
    BigDecimal price,

    @NotNull(message = "Informe o estoque")
    @PositiveOrZero(message = "O estoque não pode ser negativo")
    Integer stock,

    @Size(max = 255, message = "O link da imagem deve ter até 255 caracteres")
    String imageUrl,

    @NotNull(message = "Informe se o produto está ativo")
    Boolean active
) {}
