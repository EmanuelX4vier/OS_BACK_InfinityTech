package com.infinity.os.repository;

import com.infinity.os.entity.OrderServiceCompletion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OrderServiceCompletionRepository
        extends JpaRepository<OrderServiceCompletion, Long> {

    Optional<OrderServiceCompletion> findByOrderServiceOrderId(Long orderId);

    boolean existsByOrderServiceOrderId(Long orderId);
}