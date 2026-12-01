package com.infinity.os.repository;

import com.infinity.os.entity.OrderServiceItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderServiceItemRepository
        extends JpaRepository<OrderServiceItem, Long> {

    List<OrderServiceItem> findByOrderServiceOrderId(Long orderId);
}