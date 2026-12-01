package com.infinity.os.dto;

import jakarta.validation.constraints.NotBlank;

public record OrderServiceRequestDTO(
        @NotBlank String serialEquip,
        @NotBlank String descricao
) {}