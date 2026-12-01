package com.infinity.os.entity;


import com.infinity.os.types.OrderStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "order_service")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderService {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long orderId;

    @ManyToOne
    @JoinColumn(name = "serial_equip", nullable = false)
    private Equip equip;

    @ManyToOne
    @JoinColumn(name = "id_client", nullable = false)
    private Client client;

    @Column(nullable = false)
    private String descricao;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus orderStatus = OrderStatus.ABERTO;

    @Column(name = "data_cadastro", nullable = false, updatable = false)
    private LocalDateTime dataCadastro;

    @Column(name = "data_atualizacao", nullable = false)
    private LocalDateTime dataAtualizacao;

    @Column(name = "data_conclusao")
    private LocalDateTime dataConclusao;

    @ManyToOne
    @JoinColumn(name = "atendente_Responsavel", nullable = false)
    private User atendenteResponsavel;

    @ManyToOne
    @JoinColumn(name = "tec_Responsavel")
    private User tecnicoResponsavel;

    @Builder.Default
    @OneToMany(mappedBy = "orderService")
    private List<OrderServiceItem> itens = new ArrayList<>();

    @Version
    private Long version;

    @PrePersist
    private void registrarCadastro(){
        this.dataCadastro = LocalDateTime.now();
        atualizarData();
    }

    @PreUpdate
    private void atualizarData(){
        this.dataAtualizacao = LocalDateTime.now();
    }
}
