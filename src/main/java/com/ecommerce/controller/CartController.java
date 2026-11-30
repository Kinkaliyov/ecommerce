package com.ecommerce.controller;

import com.ecommerce.dto.cart.AddCartItemRequest;
import com.ecommerce.dto.cart.CartResponse;
import com.ecommerce.dto.cart.UpdateCartItemRequest;
import com.ecommerce.service.interfaces.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping
    public ResponseEntity<CartResponse> getCart(Authentication authentication) {
        return ResponseEntity.ok(cartService.getCart(authentication.getName()));
    }

    @PostMapping("/items")
    public ResponseEntity<CartResponse> addItem(@Valid @RequestBody AddCartItemRequest request,
                                                Authentication authentication) {
        return ResponseEntity.ok(cartService.addItem(request, authentication.getName()));
    }

    @PutMapping("/items/{id}")
    public ResponseEntity<CartResponse> updateItem(@PathVariable Long id,
                                                   @Valid @RequestBody UpdateCartItemRequest request,
                                                   Authentication authentication) {
        return ResponseEntity.ok(cartService.updateItem(id, request, authentication.getName()));
    }

    @DeleteMapping("/items/{id}")
    public ResponseEntity<CartResponse> removeItem(@PathVariable Long id,
                                                   Authentication authentication) {
        return ResponseEntity.ok(cartService.removeItem(id, authentication.getName()));
    }

    @DeleteMapping
    public ResponseEntity<Void> clearCart(Authentication authentication) {
        cartService.clearCart(authentication.getName());
        return ResponseEntity.noContent().build();
    }
}