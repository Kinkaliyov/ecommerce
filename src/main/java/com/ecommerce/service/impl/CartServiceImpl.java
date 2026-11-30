package com.ecommerce.service.impl;

import com.ecommerce.dto.cart.AddCartItemRequest;
import com.ecommerce.dto.cart.CartItemResponse;
import com.ecommerce.dto.cart.CartResponse;
import com.ecommerce.dto.cart.UpdateCartItemRequest;
import com.ecommerce.entity.Cart;
import com.ecommerce.entity.CartItem;
import com.ecommerce.entity.Product;
import com.ecommerce.entity.User;
import com.ecommerce.repository.CartItemRepository;
import com.ecommerce.repository.CartRepository;
import com.ecommerce.repository.ProductRepository;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.service.interfaces.CartService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public CartResponse getCart(String username) {
        Cart cart = findCart(username);
        return mapToResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse addItem(AddCartItemRequest request, String username) {
        Cart cart = findCart(username);
        Product product = findProduct(request.getProductId());

        CartItem existingItem = cartItemRepository.findByCartAndProduct(cart, product)
                .orElse(null);
        int alreadyInCart = (existingItem == null) ? 0 : existingItem.getQuantity();
        int totalRequested = alreadyInCart + request.getQuantity();

        if (product.getAmount() < totalRequested) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Not enough stock. Available: " + product.getAmount()
                            + ", already in cart: " + alreadyInCart);
        }

        if (existingItem != null) {
            existingItem.setQuantity(totalRequested);
            cartItemRepository.save(existingItem);
        } else {
            cartItemRepository.save(CartItem.builder()
                    .cart(cart)
                    .product(product)
                    .quantity(request.getQuantity())
                    .build());
        }

        return mapToResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse updateItem(Long itemId, UpdateCartItemRequest request, String username) {
        Cart cart = findCart(username);
        CartItem item = findOwnedItem(itemId, cart);

        Product product = item.getProduct();
        if (product.getAmount() < request.getQuantity()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Not enough stock. Available: " + product.getAmount());
        }

        item.setQuantity(request.getQuantity());
        cartItemRepository.save(item);
        return mapToResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse removeItem(Long itemId, String username) {
        Cart cart = findCart(username);
        CartItem item = findOwnedItem(itemId, cart);
        cartItemRepository.delete(item);
        return mapToResponse(cart);
    }

    @Override
    @Transactional
    public void clearCart(String username) {
        Cart cart = findCart(username);
        cartItemRepository.deleteAllByCart(cart);
    }


    private Cart findCart(String username) {
        User user = findUser(username);
        return cartRepository.findByUser(user)
                .orElseGet(() -> cartRepository.save(Cart.builder().user(user).build()));
    }

    private Product findProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Product not found with id: " + id));
    }

    private User findUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "User not found: " + username));
    }

    private CartItem findOwnedItem(Long itemId, Cart cart) {
        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Cart item not found with id: " + itemId));
        if (!item.getCart().getId().equals(cart.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "You don't have access to this cart item");
        }
        return item;
    }

    private CartResponse mapToResponse(Cart cart) {
        List<CartItem> items = cartItemRepository.findByCart(cart);

        List<CartItemResponse> itemResponses = items.stream()
                .map(this::mapToItemResponse)
                .toList();

        BigDecimal total = itemResponses.stream()
                .map(CartItemResponse::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return CartResponse.builder()
                .id(cart.getId())
                .items(itemResponses)
                .totalPrice(total)
                .build();
    }

    private CartItemResponse mapToItemResponse(CartItem item) {
        Product p = item.getProduct();
        BigDecimal subtotal = p.getPrice()
                .multiply(BigDecimal.valueOf(item.getQuantity()));

        return CartItemResponse.builder()
                .id(item.getId())
                .productId(p.getId())
                .productName(p.getBrand() + " " + p.getModel())
                .imageUrl(p.getImageUrl())
                .price(p.getPrice())
                .quantity(item.getQuantity())
                .subtotal(subtotal)
                .build();
    }
}