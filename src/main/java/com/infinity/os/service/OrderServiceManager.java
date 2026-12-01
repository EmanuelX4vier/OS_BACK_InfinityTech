package com.infinity.os.service;

import com.infinity.os.dto.*;
import com.infinity.os.entity.OrderService;
import com.infinity.os.entity.OrderServiceCompletion;

public interface OrderServiceManager {

    OrderServiceResponseDTO createOrder(OrderServiceRequestDTO dto);

    OrderServiceResponseDTO assignTechnician(Long orderId, Long technicianId);

    OrderServiceResponseDTO startAnalysis(Long orderId);

    void addItem(Long orderId, OrderServiceItemRequestDTO dto);

    OrderServiceResponseDTO submitBudget(Long orderId);

    OrderServiceResponseDTO approveFinancialBudget(Long orderId);

    OrderServiceResponseDTO clientDecision(Long orderId, boolean approved);

    OrderServiceResponseDTO startExecution(Long orderId);

    OrderServiceCompletion completeOrder(
            Long orderId,
            OrderServiceCompletionDTO dto
    );

    OrderServiceResponseDTO cancelOrder(Long orderId);
}