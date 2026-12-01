package com.infinity.os.dto;

import com.infinity.os.types.OrderServiceItemType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record OrderServiceItemRequestDTO(

        @NotNull
        OrderServiceItemType tipo,

        String codigoProduto,

        @NotBlank
        String descricao,

        @NotNull
        @Positive
        Integer quantidade,

        @NotNull
        @DecimalMin("0.01")
        BigDecimal valorUnitario
) {}