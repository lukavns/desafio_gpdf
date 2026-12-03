package com.gpdf.catalog.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.gpdf.catalog.entity.Order;

import lombok.Builder;

@Builder
public record OrderResponseDto(
    Long id,
    String customer,
    List<OrderItemResponseDto> items,
    BigDecimal total,
    Address address,
    LocalDateTime createdAt
) {
    public record Address(
        String cep,
        String street,
        String number,
        String complement,
        String neighborhood,
        String city,
        String state
    ) {}

    public static OrderResponseDto from(Order order) {
        return OrderResponseDto.builder()
                .id(order.getId())
                .customer(order.getUser().getName())
                .items(order.getItems().stream().map(OrderItemResponseDto::from).toList())
                .total(order.getTotal())
                .address(new Address(
                        order.getCep(),
                        order.getStreet(),
                        order.getNumber(),
                        order.getComplement(),
                        order.getNeighborhood(),
                        order.getCity(),
                        order.getState()
                ))
                .createdAt(order.getCreatedAt())
                .build();
    }
}
