package com.intellisupport.payment.Repository;

import com.intellisupport.payment.entity.Payment;
import com.intellisupport.payment.entity.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByPaymentReference(String paymentReference);

    Optional<Payment> findByStripeSessionId(String stripeSessionId);

    Optional<Payment> findByStripePaymentIntentId(String stripePaymentIntentId);

    List<Payment> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    List<Payment> findByOrderNumber(String orderNumber);

    List<Payment> findByStatus(PaymentStatus status);

    boolean existsByPaymentReference(String paymentReference);
}