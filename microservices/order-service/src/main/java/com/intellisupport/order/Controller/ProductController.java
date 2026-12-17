package com.intellisupport.order.Controller;


import com.intellisupport.order.DTO.request.ProductRequest;
import com.intellisupport.order.DTO.response.ProductResponse;
import com.intellisupport.order.Service.ProductService;
import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;


    @PostMapping
    public ResponseEntity<List<ProductResponse>> createProduct(
            @Valid @RequestBody List<ProductRequest> request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(productService.createProduct(request));
    }


    @GetMapping
    public ResponseEntity<List<ProductResponse>> getAllProducts() {

        return ResponseEntity.ok(
                productService.getAllProducts()
        );
    }


    @GetMapping("/{productCode}")
    public ResponseEntity<ProductResponse> getProduct(
            @PathVariable String productCode) {

        return ResponseEntity.ok(
                productService.getProductByCode(productCode)
        );
    }


    @PutMapping("/{id}")
    public ResponseEntity<ProductResponse> updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody ProductRequest request) {

        return ResponseEntity.ok(
                productService.updateProduct(id, request)
        );
    }


    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(
            @PathVariable Long id) {

        productService.deleteProduct(id);

        return ResponseEntity.noContent().build();
    }
}