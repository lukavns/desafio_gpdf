package com.gpdf.catalog.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import com.gpdf.catalog.dto.AddressDto;
import com.gpdf.catalog.dto.CreateOrderDto;
import com.gpdf.catalog.dto.OrderItemDto;
import com.gpdf.catalog.dto.response.CepResponseDto;
import com.gpdf.catalog.dto.response.OrderResponseDto;
import com.gpdf.catalog.entity.Order;
import com.gpdf.catalog.entity.OrderItem;
import com.gpdf.catalog.entity.Product;
import com.gpdf.catalog.entity.User;
import com.gpdf.catalog.enums.PaymentMethod;
import com.gpdf.catalog.exception.BadRequestException;
import com.gpdf.catalog.exception.ConflictException;
import com.gpdf.catalog.exception.ResourceNotFoundException;
import com.gpdf.catalog.exception.ServiceUnavailableException;
import com.gpdf.catalog.repository.OrderRepository;
import com.gpdf.catalog.repository.ProductRepository;
import com.gpdf.catalog.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final CepService cepService;
    private final TransactionTemplate transactionTemplate;

    @Transactional(readOnly = true)
    public List<OrderResponseDto> getOrders(String username, boolean isAdmin) {
        List<Order> orders = isAdmin
                ? orderRepository.findAllByOrderByCreatedAtDesc()
                : orderRepository.findByUserUsernameOrderByCreatedAtDesc(username);

        return orders.stream()
                .map(OrderResponseDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponseDto getOrderById(Long orderId, String username, boolean isAdmin) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido não encontrado"));

        if (!isAdmin && !order.getUser().getUsername().equals(username)) {
            throw new AccessDeniedException("Order belongs to another user");
        }

        return OrderResponseDto.from(order);
    }

    public OrderResponseDto createOrder(CreateOrderDto dto, String username) {
        // the CEP lookup can take a few seconds, so it runs before the transaction opens
        AddressDto address = resolveAddress(dto.address());

        return transactionTemplate.execute(status -> placeOrder(dto, address, username));
    }

    private OrderResponseDto placeOrder(CreateOrderDto dto, AddressDto address, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));

        // TreeMap keeps the ids sorted, so every order locks the product rows in the same sequence
        Map<Long, Integer> quantities = dto.items().stream()
                .collect(Collectors.toMap(OrderItemDto::productId, OrderItemDto::quantity, Integer::sum, TreeMap::new));

        Map<Long, Product> products = productRepository.findAllById(quantities.keySet()).stream()
                .filter(Product::getActive)
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        List<Long> missing = quantities.keySet().stream()
                .filter(id -> !products.containsKey(id))
                .toList();

        if (!missing.isEmpty()) {
            throw new BadRequestException("Produto não encontrado ou inativo: " + joinIds(missing));
        }

        List<String> withoutStock = quantities.entrySet().stream()
                .filter(entry -> products.get(entry.getKey()).getStock() < entry.getValue())
                .map(entry -> stockMessage(products.get(entry.getKey()), entry.getValue()))
                .toList();

        if (!withoutStock.isEmpty()) {
            throw new ConflictException("Estoque insuficiente: " + String.join("; ", withoutStock));
        }

        Order order = buildOrder(user, address, dto.paymentMethod());
        BigDecimal total = BigDecimal.ZERO;

        for (Map.Entry<Long, Integer> entry : quantities.entrySet()) {
            Product product = products.get(entry.getKey());
            int quantity = entry.getValue();

            if (productRepository.decreaseStock(product.getId(), quantity) == 0) {
                throw new ConflictException("Estoque insuficiente para " + product.getName() + ", tente novamente");
            }

            BigDecimal subtotal = product.getPrice().multiply(BigDecimal.valueOf(quantity));
            total = total.add(subtotal);

            order.addItem(OrderItem.builder()
                    .product(product)
                    .quantity(quantity)
                    .unitPrice(product.getPrice())
                    .subtotal(subtotal)
                    .build());
        }

        order.setTotal(total);

        return OrderResponseDto.from(orderRepository.save(order));
    }

    private AddressDto resolveAddress(AddressDto address) {
        String cep = CepService.normalize(address.cep());

        if (isComplete(address)) {
            return address;
        }

        CepResponseDto found;

        try {
            found = cepService.find(cep);
        } catch (ResourceNotFoundException | ServiceUnavailableException ex) {
            throw new BadRequestException(ex.getMessage());
        }

        return new AddressDto(
                cep,
                firstFilled(address.street(), found.street()),
                address.number(),
                address.complement(),
                firstFilled(address.neighborhood(), found.neighborhood()),
                firstFilled(address.city(), found.city()),
                firstFilled(address.state(), found.state())
        );
    }

    private Order buildOrder(User user, AddressDto address, PaymentMethod paymentMethod) {
        if (!isComplete(address)) {
            throw new BadRequestException("Endereço incompleto, informe rua, bairro, cidade e UF");
        }

        return Order.builder()
                .user(user)
                .paymentMethod(paymentMethod)
                .cep(CepService.normalize(address.cep()))
                .street(address.street().trim())
                .number(address.number().trim())
                .complement(StringUtils.hasText(address.complement()) ? address.complement().trim() : null)
                .neighborhood(address.neighborhood().trim())
                .city(address.city().trim())
                .state(address.state().trim().toUpperCase())
                .build();
    }

    private boolean isComplete(AddressDto address) {
        return StringUtils.hasText(address.street())
                && StringUtils.hasText(address.neighborhood())
                && StringUtils.hasText(address.city())
                && StringUtils.hasText(address.state());
    }

    private String firstFilled(String value, String fallback) {
        return StringUtils.hasText(value) ? value : fallback;
    }

    private String stockMessage(Product product, int requested) {
        return product.getName() + " (disponível: " + product.getStock() + ", pedido: " + requested + ")";
    }

    private String joinIds(List<Long> ids) {
        return ids.stream().map(String::valueOf).collect(Collectors.joining(", "));
    }
}
