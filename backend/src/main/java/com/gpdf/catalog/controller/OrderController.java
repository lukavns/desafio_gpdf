package com.gpdf.catalog.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gpdf.catalog.dto.CreateOrderDto;
import com.gpdf.catalog.dto.response.OrderResponseDto;
import com.gpdf.catalog.service.OrderService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    @GetMapping
    public ResponseEntity<List<OrderResponseDto>> getOrders(Authentication authentication) {
        List<OrderResponseDto> orders = orderService.getOrders(authentication.getName(), Roles.isAdmin(authentication));
        return ResponseEntity.ok(orders);
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<OrderResponseDto> getOrderById(@PathVariable Long orderId, Authentication authentication) {
        OrderResponseDto order = orderService.getOrderById(orderId, authentication.getName(), Roles.isAdmin(authentication));
        return ResponseEntity.ok(order);
    }

    @PostMapping
    public ResponseEntity<OrderResponseDto> createOrder(@Valid @RequestBody CreateOrderDto dto, Authentication authentication) {
        OrderResponseDto order = orderService.createOrder(dto, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(order);
    }
}
