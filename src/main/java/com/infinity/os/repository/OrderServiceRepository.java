package com.infinity.os.repository;

import com.infinity.os.entity.OrderService;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface OrderServiceRepository
        extends JpaRepository<OrderService, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM OrderService o WHERE o.orderId = :id")
    Optional<OrderService> findByIdForUpdate(@Param("id") Long id);
}