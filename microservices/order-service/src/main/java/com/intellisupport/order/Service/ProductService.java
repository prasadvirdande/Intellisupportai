package com.intellisupport.order.Service;

import com.intellisupport.order.DTO.request.ProductRequest;
import com.intellisupport.order.DTO.response.ProductResponse;
import com.intellisupport.order.entity.Product;
import com.intellisupport.order.entity.ProductStatus;
import com.intellisupport.order.repository.ProductRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;


    @Transactional
    public ProductResponse createProduct(ProductRequest request) {

        if (productRepository.existsByProductCode(request.getProductCode())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Product already exists"
            );
        }

        Product product = Product.builder()
                .productCode(request.getProductCode())
                .name(request.getName())
                .description(request.getDescription())
                .price(request.getPrice())
                .status(ProductStatus.AVAILABLE)
                .build();

        Product savedProduct = productRepository.save(product);

        return mapToResponse(savedProduct);
    }


    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProducts() {

        return productRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductByCode(String productCode) {

        Product product = productRepository.findByProductCode(productCode)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found"
                ));

        return mapToResponse(product);
    }

    // Update Product
    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request) {

        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found"
                ));

        if (product.getStatus() == ProductStatus.DISCONTINUED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot update a discontinued product"
            );
        }

        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());

        return mapToResponse(productRepository.save(product));
    }

    // Soft Delete Product
    @Transactional
    public void deleteProduct(Long id) {

        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found"
                ));

        product.setStatus(ProductStatus.DISCONTINUED);

        productRepository.save(product);
    }

    // Entity To DTO
    private ProductResponse mapToResponse(Product product) {

        return ProductResponse.builder()
                .id(product.getId())
                .productCode(product.getProductCode())
                .name(product.getName())
                .description(product.getDescription())
                .price(product.getPrice())
                .status(product.getStatus())
                .build();
    }
}