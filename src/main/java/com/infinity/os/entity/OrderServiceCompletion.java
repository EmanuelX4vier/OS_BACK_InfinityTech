package com.infinity.os.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "order_service_completion",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_completion_order",
                columnNames = "order_id"
        )
)
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderServiceCompletion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "order_id", nullable = false, unique = true)
    private OrderService orderService;

    @ManyToOne
    @JoinColumn(name = "technician_id", nullable = false)
    private User technician;

    @Column(nullable = false)
    private LocalDateTime dataConclusao;

    @Column(nullable = false)
    private String observacao;

    @PrePersist
    private void registrarConclusao() {
        this.dataConclusao = LocalDateTime.now();
    }
}