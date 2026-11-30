package com.ecommerce.service.interfaces;

import com.ecommerce.dto.cart.AddCartItemRequest;
import com.ecommerce.dto.cart.CartResponse;
import com.ecommerce.dto.cart.UpdateCartItemRequest;

public interface CartService {

    CartResponse getCart(String username);

    CartResponse addItem(AddCartItemRequest request, String username);

    CartResponse updateItem(Long itemId, UpdateCartItemRequest request, String username);

    CartResponse removeItem(Long itemId, String username);

    void clearCart(String username);
}