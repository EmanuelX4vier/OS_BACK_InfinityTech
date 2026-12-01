package com.infinity.os.dto.userdto.pass;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserPassChangeDTO {

    @NotBlank
    private String senhaAtual;
    @NotBlank
    @Size(min = 6)
    private String novaSenha;
    @NotBlank
    @Size(min = 6)
    private String repetirNovaSenha;

}
