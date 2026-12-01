package com.infinity.os.dto;

import com.infinity.os.types.OrderStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrderServiceResponseDTO(
        Long orderId,
        String serialEquip,
        Long clientId,
        String descricao,
        OrderStatus orderStatus,
        BigDecimal valorTotal,
        LocalDateTime dataCadastro,
        LocalDateTime dataConclusao
) {}