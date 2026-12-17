package com.intellisupport.order.Service;

import com.intellisupport.order.DTO.event.ProductEvent;
import com.intellisupport.order.entity.read.ProcessedEvent;
import com.intellisupport.order.entity.read.ProductReadModel;
import com.intellisupport.order.repository.read.ProcessedEventRepository;
import com.intellisupport.order.repository.read.ProductReadRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductReadService {

    private final ProductReadRepository productReadRepository;
    private final ProcessedEventRepository processedEventRepository;

    @Transactional("readTransactionManager")
    public void processEvent(ProductEvent event) {

        if (processedEventRepository.existsById(event.getEventId())) {
            return;
        }

        ProductReadModel product = productReadRepository
                .findById(event.getProductId())
                .orElseGet(ProductReadModel::new);

        product.setId(event.getProductId());
        product.setProductCode(event.getProductCode());
        product.setName(event.getName());
        product.setDescription(event.getDescription());
        product.setPrice(event.getPrice());
        product.setStatus(event.getStatus());

        productReadRepository.save(product);

        processedEventRepository.save(
                ProcessedEvent.builder()
                        .eventId(event.getEventId())
                        .build()
        );
    }
}
