package com.ecommerce.service.impl;

import com.ecommerce.dto.order.OrderItemResponse;
import com.ecommerce.dto.order.OrderRequest;
import com.ecommerce.dto.order.OrderResponse;
import com.ecommerce.dto.order.OrderStatusUpdateRequest;
import com.ecommerce.entity.*;
import com.ecommerce.entity.enums.OrderStatus;
import com.ecommerce.entity.enums.Role;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.exception.ConflictException;
import com.ecommerce.exception.ForbiddenException;
import com.ecommerce.exception.NotFoundException;
import com.ecommerce.repository.*;
import com.ecommerce.service.interfaces.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public OrderResponse createOrder(OrderRequest request, String username) {
        User user = findUser(username);
        Cart cart = cartRepository.findByUser(user)
                .orElseThrow(() -> new NotFoundException("Cart not found"));

        List<CartItem> cartItems = cartItemRepository.findByCart(cart);
        if (cartItems.isEmpty()) {
            throw new BadRequestException("Cart is empty");
        }

        for (CartItem ci : cartItems) {
            Product p = ci.getProduct();
            if (p.getAmount() < ci.getQuantity()) {
                throw new ConflictException("Not enough stock for product: " + p.getBrand() + " " + p.getModel()
                        + ". Available: " + p.getAmount() + ", requested: " + ci.getQuantity());
            }
        }

        BigDecimal total = cartItems.stream()
                .map(ci -> ci.getProduct().getPrice().multiply(BigDecimal.valueOf(ci.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Order order = Order.builder()
                .user(user)
                .totalPrice(total)
                .status(OrderStatus.PENDING)
                .name(request.getName())
                .surname(request.getSurname())
                .email(request.getEmail())
                .phone(request.getPhone())
                .country(request.getCountry())
                .city(request.getCity())
                .address(request.getAddress())
                .zipCode(request.getZipCode())
                .build();
        Order savedOrder = orderRepository.save(order);

        for (CartItem ci : cartItems) {
            Product p = ci.getProduct();

            OrderItem orderItem = OrderItem.builder()
                    .order(savedOrder)
                    .product(p)
                    .quantity(ci.getQuantity())
                    .price(p.getPrice())
                    .build();
            orderItemRepository.save(orderItem);

            p.setAmount(p.getAmount() - ci.getQuantity());
            productRepository.save(p);
        }

        cartItemRepository.deleteAllByCart(cart);
        return mapToResponse(savedOrder);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getMyOrders(String username) {
        User user = findUser(username);
        return orderRepository.findByUserOrderByCreatedAtDesc(user).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id, String username) {
        Order order = findOrder(id);
        User user = findUser(username);

        if (user.getRole() != Role.ADMIN && !order.getUser().getId().equals(user.getId())) {
            throw new ForbiddenException("You don't have access to this order");
        }
        return mapToResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders() {
        return orderRepository.findAll().stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public OrderResponse updateStatus(Long id, OrderStatusUpdateRequest request) {
        Order order = findOrder(id);

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new ConflictException("Cannot change status of an order in state: " + order.getStatus());
        }

        OrderStatus newStatus = request.getStatus();
        if (newStatus == OrderStatus.PENDING) {
            throw new BadRequestException("Status cannot be set back to PENDING");
        }

        if (newStatus == OrderStatus.CANCELLED) {
            List<OrderItem> items = orderItemRepository.findByOrder(order);
            for (OrderItem oi : items) {
                Product p = oi.getProduct();
                p.setAmount(p.getAmount() + oi.getQuantity());
                productRepository.save(p);
            }
        }

        order.setStatus(newStatus);
        return mapToResponse(orderRepository.save(order));
    }

    private Order findOrder(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Order not found with id: " + id));
    }

    private User findUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new NotFoundException("User not found: " + username));
    }

    private OrderResponse mapToResponse(Order order) {
        List<OrderItem> orderItems = orderItemRepository.findByOrder(order);

        List<OrderItemResponse> items = orderItems.stream()
                .map(oi -> {
                    Product p = oi.getProduct();
                    BigDecimal subtotal = oi.getPrice().multiply(BigDecimal.valueOf(oi.getQuantity()));
                    return OrderItemResponse.builder()
                            .id(oi.getId())
                            .productId(p.getId())
                            .productName(p.getBrand() + " " + p.getModel())
                            .imageUrl(p.getImageUrl())
                            .quantity(oi.getQuantity())
                            .price(oi.getPrice())
                            .subtotal(subtotal)
                            .build();
                })
                .toList();

        return OrderResponse.builder()
                .id(order.getId())
                .totalPrice(order.getTotalPrice())
                .status(order.getStatus().name())
                .createdAt(order.getCreatedAt())
                .name(order.getName())
                .surname(order.getSurname())
                .email(order.getEmail())
                .phone(order.getPhone())
                .country(order.getCountry())
                .city(order.getCity())
                .address(order.getAddress())
                .zipCode(order.getZipCode())
                .items(items)
                .build();
    }
}