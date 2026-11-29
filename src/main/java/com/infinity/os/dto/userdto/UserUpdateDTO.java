package com.infinity.os.dto.userdto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserUpdateDTO {

    private String nome;
    private String email;
    private String senha;


}
