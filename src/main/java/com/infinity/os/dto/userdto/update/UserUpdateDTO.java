package com.infinity.os.dto.userdto.update;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserUpdateDTO {

    @Pattern(regexp = ".*\\S.*")
    private String nome;
    @Pattern(regexp = ".*\\S.*")
    @Email(message = "Email inválido!")
    private String email;

}
