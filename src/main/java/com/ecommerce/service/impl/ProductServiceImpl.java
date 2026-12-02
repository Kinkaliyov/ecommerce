package com.ecommerce.service.impl;

import com.ecommerce.dto.product.ProductRequest;
import com.ecommerce.dto.product.ProductResponse;
import com.ecommerce.entity.Category;
import com.ecommerce.entity.Product;
import com.ecommerce.entity.User;
import com.ecommerce.entity.enums.Role;
import com.ecommerce.exception.ForbiddenException;
import com.ecommerce.exception.NotFoundException;
import com.ecommerce.filter.ProductFilter;
import com.ecommerce.filter.ProductSpecification;
import com.ecommerce.repository.CategoryRepository;
import com.ecommerce.repository.ProductRepository;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.service.interfaces.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProducts() {
        return productRepository.findAll().stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {
        return mapToResponse(findProduct(id));
    }

    @Override
    @Transactional
    public ProductResponse createProduct(ProductRequest request, String username) {
        User seller = findUser(username);
        Category category = findCategory(request.getCategoryId());

        Product product = Product.builder()
                .brand(request.getBrand())
                .model(request.getModel())
                .description(request.getDescription())
                .price(request.getPrice())
                .amount(request.getAmount())
                .rating(request.getRating() != null ? request.getRating() : 0.0)
                .category(category)
                .seller(seller)
                .build();

        return mapToResponse(productRepository.save(product));
    }

    @Override
    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request, String username) {
        User user = findUser(username);
        Product product = findProduct(id);
        assertOwnerOrAdmin(product, user);

        Category category = findCategory(request.getCategoryId());

        product.setBrand(request.getBrand());
        product.setModel(request.getModel());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setAmount(request.getAmount());
        if (request.getRating() != null) {
            product.setRating(request.getRating());
        }
        product.setCategory(category);

        return mapToResponse(productRepository.save(product));
    }

    @Override
    @Transactional
    public void deleteProduct(Long id, String username) {
        User user = findUser(username);
        Product product = findProduct(id);
        assertOwnerOrAdmin(product, user);
        productRepository.delete(product);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> getMyProducts(String username) {
        User seller = findUser(username);
        return productRepository.findBySeller(seller).stream()
                .map(this::mapToResponse)
                .toList();
    }

    private Product findProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Product not found with id: " + id));
    }

    private Category findCategory(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Category not found with id: " + id));
    }

    private User findUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new NotFoundException("User not found: " + username));
    }

    private void assertOwnerOrAdmin(Product product, User user) {
        if (user.getRole() == Role.ADMIN) {
            return;
        }
        if (!product.getSeller().getId().equals(user.getId())) {
            throw new ForbiddenException("You can only modify your own products");
        }
    }

    private ProductResponse mapToResponse(Product product) {
        return ProductResponse.builder()
                .id(product.getId())
                .brand(product.getBrand())
                .model(product.getModel())
                .description(product.getDescription())
                .price(product.getPrice())
                .amount(product.getAmount())
                .imageUrl(product.getImageUrl())
                .rating(product.getRating())
                .categoryId(product.getCategory().getId())
                .categoryName(product.getCategory().getName())
                .sellerId(product.getSeller().getId())
                .sellerUsername(product.getSeller().getUsername())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductResponse> getFilteredProducts(ProductFilter filter, Pageable pageable) {
        Specification<Product> spec = ProductSpecification.filterProducts(filter);
        return productRepository.findAll(spec, pageable).map(this::mapToResponse);
    }
}