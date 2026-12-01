package com.infinity.os.dto;

import jakarta.validation.constraints.NotBlank;

public record OrderServiceCompletionDTO(
        @NotBlank String observacao
) {}