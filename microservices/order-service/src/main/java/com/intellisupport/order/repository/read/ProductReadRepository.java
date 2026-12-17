package com.intellisupport.order.repository.read;

import com.intellisupport.order.entity.read.ProductReadModel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProductReadRepository
        extends JpaRepository<ProductReadModel, Long> {

    Optional<ProductReadModel> findByProductCode(String productCode);
}
