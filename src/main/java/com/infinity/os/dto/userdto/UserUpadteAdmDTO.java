package com.infinity.os.dto.userdto;

import com.infinity.os.types.Functions;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserUpadteAdmDTO {

    private String nome;
    private String email;
    private String senha;
    private Functions funcao;

}
