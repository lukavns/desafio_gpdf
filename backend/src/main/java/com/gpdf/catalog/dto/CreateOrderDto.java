package com.gpdf.catalog.dto;

import java.util.List;

import com.gpdf.catalog.enums.PaymentMethod;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateOrderDto(
    @NotEmpty(message = "O pedido precisa de pelo menos um item")
    @Size(max = 50, message = "O pedido pode ter no máximo 50 itens")
    List<@NotNull(message = "Item inválido") @Valid OrderItemDto> items,

    @NotNull(message = "Informe o endereço de entrega")
    @Valid
    AddressDto address,

    @NotNull(message = "Escolha a forma de pagamento")
    PaymentMethod paymentMethod
) {}
