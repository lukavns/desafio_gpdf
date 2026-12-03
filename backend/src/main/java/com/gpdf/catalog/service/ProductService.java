package com.gpdf.catalog.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.gpdf.catalog.dto.CreateProductDto;
import com.gpdf.catalog.dto.UpdateProductDto;
import com.gpdf.catalog.dto.response.ProductResponseDto;
import com.gpdf.catalog.entity.Product;
import com.gpdf.catalog.exception.ResourceNotFoundException;
import com.gpdf.catalog.repository.ProductRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;

    @Transactional(readOnly = true)
    public List<ProductResponseDto> getProducts(boolean includeInactive) {
        List<Product> products = includeInactive
                ? productRepository.findAllByOrderByNameAsc()
                : productRepository.findByActiveTrueOrderByNameAsc();

        return products.stream()
                .map(ProductResponseDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponseDto getProductById(Long productId, boolean includeInactive) {
        Product product = findProduct(productId);

        if (!product.getActive() && !includeInactive) {
            throw new ResourceNotFoundException("Produto não encontrado");
        }

        return ProductResponseDto.from(product);
    }

    @Transactional
    public ProductResponseDto createProduct(CreateProductDto dto) {
        Product product = Product.builder()
                .name(dto.name().trim())
                .description(dto.description())
                .price(dto.price())
                .stock(dto.stock())
                .imageUrl(blankToNull(dto.imageUrl()))
                .build();

        return ProductResponseDto.from(productRepository.save(product));
    }

    @Transactional
    public ProductResponseDto updateProduct(Long productId, UpdateProductDto dto) {
        Product product = findProduct(productId);

        product.setName(dto.name().trim());
        product.setDescription(dto.description());
        product.setPrice(dto.price());
        product.setStock(dto.stock());
        product.setImageUrl(blankToNull(dto.imageUrl()));
        product.setActive(dto.active());

        return ProductResponseDto.from(productRepository.saveAndFlush(product));
    }

    @Transactional
    public void deactivateProduct(Long productId) {
        Product product = findProduct(productId);
        product.setActive(false);
    }

    private String blankToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private Product findProduct(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado"));
    }
}
