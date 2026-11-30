package com.infinity.os.dto.userdto.update;

import com.infinity.os.types.Functions;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserUpdateAdmDTO {

    private String nome;
    private String email;
    private String senha;
    private Functions funcao;

}
