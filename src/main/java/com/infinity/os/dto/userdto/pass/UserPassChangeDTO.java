package com.infinity.os.dto.userdto.pass;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserPassChangeDTO {

    private String senhaAtual;
    private String novaSenha;
    private String repetirNovaSenha;

}
