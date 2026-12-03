package com.gpdf.catalog.dto.response;

import java.math.BigDecimal;

import com.gpdf.catalog.entity.Product;

import lombok.Builder;

@Builder
public record ProductResponseDto(
    Long id,
    String name,
    String description,
    BigDecimal price,
    Integer stock,
    String imageUrl,
    Boolean active
) {
    public static ProductResponseDto from(Product product) {
        return ProductResponseDto.builder()
                .id(product.getId())
                .name(product.getName())
                .description(product.getDescription())
                .price(product.getPrice())
                .stock(product.getStock())
                .imageUrl(product.getImageUrl())
                .active(product.getActive())
                .build();
    }
}
