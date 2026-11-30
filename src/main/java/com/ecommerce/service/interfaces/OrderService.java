package com.ecommerce.service.interfaces;

import com.ecommerce.dto.order.OrderRequest;
import com.ecommerce.dto.order.OrderResponse;
import com.ecommerce.dto.order.OrderStatusUpdateRequest;

import java.util.List;

public interface OrderService {

    OrderResponse createOrder(OrderRequest request, String username);

    List<OrderResponse> getMyOrders(String username);

    OrderResponse getOrderById(Long id, String username);

    List<OrderResponse> getAllOrders();

    OrderResponse updateStatus(Long id, OrderStatusUpdateRequest request);
}