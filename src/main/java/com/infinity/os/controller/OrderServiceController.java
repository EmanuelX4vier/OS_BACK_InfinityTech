package com.infinity.os.controller;

import com.infinity.os.dto.*;
import com.infinity.os.entity.OrderServiceCompletion;
import com.infinity.os.service.OrderServiceManager;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderServiceController {

    private final OrderServiceManager service;

    @PostMapping
    public ResponseEntity<OrderServiceResponseDTO> create(
            @RequestBody @Valid OrderServiceRequestDTO dto) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.createOrder(dto));
    }

    @PatchMapping("/{id}/technician/{technicianId}")
    public ResponseEntity<OrderServiceResponseDTO> assignTechnician(
            @PathVariable Long id,
            @PathVariable Long technicianId) {

        return ResponseEntity.ok(
                service.assignTechnician(id, technicianId)
        );
    }

    @PatchMapping("/{id}/analysis")
    public ResponseEntity<OrderServiceResponseDTO> startAnalysis(
            @PathVariable Long id) {

        return ResponseEntity.ok(service.startAnalysis(id));
    }

    @PostMapping("/{id}/items")
    public ResponseEntity<Void> addItem(
            @PathVariable Long id,
            @RequestBody @Valid OrderServiceItemRequestDTO dto) {

        service.addItem(id, dto);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PostMapping("/{id}/budget")
    public ResponseEntity<OrderServiceResponseDTO> submitBudget(
            @PathVariable Long id) {

        return ResponseEntity.ok(service.submitBudget(id));
    }

    @PostMapping("/{id}/financial-approval")
    public ResponseEntity<OrderServiceResponseDTO> approveFinancial(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                service.approveFinancialBudget(id)
        );
    }

    @PostMapping("/{id}/client-decision")
    public ResponseEntity<OrderServiceResponseDTO> clientDecision(
            @PathVariable Long id,
            @RequestParam boolean approved) {

        return ResponseEntity.ok(
                service.clientDecision(id, approved)
        );
    }

    @PostMapping("/{id}/execution")
    public ResponseEntity<OrderServiceResponseDTO> startExecution(
            @PathVariable Long id) {

        return ResponseEntity.ok(service.startExecution(id));
    }

    @PostMapping("/{id}/completion")
    public ResponseEntity<OrderServiceCompletion> complete(
            @PathVariable Long id,
            @RequestBody @Valid OrderServiceCompletionDTO dto) {

        return ResponseEntity.ok(service.completeOrder(id, dto));
    }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<OrderServiceResponseDTO> cancel(
            @PathVariable Long id) {

        return ResponseEntity.ok(service.cancelOrder(id));
    }
}