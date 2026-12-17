package com.intellisupport.order.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.intellisupport.order.DTO.event.ProductEvent;
import com.intellisupport.order.DTO.request.ProductRequest;
import com.intellisupport.order.DTO.response.ProductResponse;

import com.intellisupport.order.entity.Product;
import com.intellisupport.order.entity.ProductStatus;
import com.intellisupport.order.entity.read.ProductReadModel;

import com.intellisupport.order.outbox.entity.OutboxEvent;
import com.intellisupport.order.outbox.repository.OutboxEventRepository;

import com.intellisupport.order.repository.ProductRepository;
import com.intellisupport.order.repository.read.ProductReadRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductReadRepository productReadRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    @Transactional("writeTransactionManager")
    public List<ProductResponse> createProduct(List<ProductRequest> requests) {

        if (requests == null || requests.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Product list cannot be empty"
            );
        }

        long uniqueCodes = requests.stream()
                .map(ProductRequest::getProductCode)
                .distinct()
                .count();

        if (uniqueCodes != requests.size()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Duplicate product codes found in request"
            );
        }

        for (ProductRequest request : requests) {

            if (productRepository.existsByProductCode(
                    request.getProductCode())) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Product already exists: " + request.getProductCode()
                );
            }
        }

        List<Product> products = requests.stream()
                .map(request -> Product.builder()
                        .productCode(request.getProductCode())
                        .name(request.getName())
                        .description(request.getDescription())
                        .price(request.getPrice())
                        .status(ProductStatus.AVAILABLE)
                        .build())
                .toList();

        List<Product> savedProducts = productRepository.saveAll(products);

        List<OutboxEvent> outboxEvents = savedProducts.stream()
                .map(product -> createOutboxEvent(
                        product,
                        "PRODUCT_CREATED"
                ))
                .toList();

        outboxEventRepository.saveAll(outboxEvents);

        return savedProducts.stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(
            value = "readTransactionManager",
            readOnly = true
    )
    public List<ProductResponse> getAllProducts() {

        return productReadRepository.findAll()
                .stream()
                .map(this::mapReadModelToResponse)
                .toList();
    }

    @Transactional(
            value = "readTransactionManager",
            readOnly = true
    )
    public ProductResponse getProductByCode(String productCode) {

        ProductReadModel product = productReadRepository
                .findByProductCode(productCode)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found"
                ));

        return mapReadModelToResponse(product);
    }
    @Transactional("writeTransactionManager")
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

        Product updatedProduct = productRepository.save(product);

        outboxEventRepository.save(
                createOutboxEvent(
                        updatedProduct,
                        "PRODUCT_UPDATED"
                )
        );

        return mapToResponse(updatedProduct);
    }

    @Transactional("writeTransactionManager")
    public void deleteProduct(Long id) {

        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found"
                ));

        if (product.getStatus() == ProductStatus.DISCONTINUED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Product is already discontinued"
            );
        }

        product.setStatus(ProductStatus.DISCONTINUED);

        Product updatedProduct = productRepository.save(product);

        outboxEventRepository.save(
                createOutboxEvent(
                        updatedProduct,
                        "PRODUCT_DISCONTINUED"
                )
        );
    }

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

    private ProductResponse mapReadModelToResponse(ProductReadModel product) {

        return ProductResponse.builder()
                .id(product.getId())
                .productCode(product.getProductCode())
                .name(product.getName())
                .description(product.getDescription())
                .price(product.getPrice())
                .status(ProductStatus.valueOf(product.getStatus()))
                .build();
    }

    private OutboxEvent createOutboxEvent(
            Product product,
            String eventType
    ) {

        UUID eventId = UUID.randomUUID();

        ProductEvent event = ProductEvent.builder()
                .eventId(eventId)
                .eventType(eventType)
                .productId(product.getId())
                .productCode(product.getProductCode())
                .name(product.getName())
                .description(product.getDescription())
                .price(product.getPrice())
                .status(product.getStatus().name())
                .createdAt(product.getCreatedAt())
                .occurredAt(LocalDateTime.now())
                .build();

        try {

            String payload = objectMapper.writeValueAsString(event);

            return OutboxEvent.builder()
                    .eventId(eventId)
                    .eventType(eventType)
                    .aggregateType("PRODUCT")
                    .aggregateId(product.getId().toString())
                    .payload(payload)
                    .published(false)
                    .createdAt(LocalDateTime.now())
                    .build();

        } catch (JsonProcessingException e) {

            throw new IllegalStateException(
                    "Failed to serialize product event",
                    e
            );
        }
    }
    @Transactional("readTransactionManager")
    public void backfillProducts() {

        List<Product> products = productRepository.findAll();

        for (Product product : products) {

            ProductReadModel readModel = new ProductReadModel();

            readModel.setId(product.getId());
            readModel.setProductCode(product.getProductCode());
            readModel.setName(product.getName());
            readModel.setDescription(product.getDescription());
            readModel.setPrice(product.getPrice());
            readModel.setStatus(product.getStatus().name());

            productReadRepository.save(readModel);
        }
    }
}