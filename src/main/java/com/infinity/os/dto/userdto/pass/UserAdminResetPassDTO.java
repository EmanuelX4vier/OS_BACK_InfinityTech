package com.infinity.os.dto.userdto.pass;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserAdminResetPassDTO {

    @NotBlank
    @Size(min = 6, message = "A senha deve ter no mínimo 6 caracteres!")
    private String novaSenha;
    @NotBlank
    @Size(min = 6, message = "A senha deve ter no mínimo 6 caracteres!")
    private String repetirNovaSenha;

}
