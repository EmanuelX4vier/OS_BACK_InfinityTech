package com.infinity.os.config;

import com.infinity.os.entity.User;
import com.infinity.os.repository.UserRepository;
import com.infinity.os.types.Functions;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdminBootstrap implements CommandLineRunner {

    @Value("${EMAIL_FU}")
    private String email;
    @Value("${SENHA_FU}")
    private String senha;
    private final UserRepository userRepository;
    private final PasswordEncoder encoder;

    @Override
    public void run(String... args) throws Exception {
        if(userRepository.count()==0){
            User firstUser = User.builder()
                    .nome("FirstUser")
                    .email(this.email)
                    .senha(encoder.encode(this.senha))
                    .funcao(Functions.ADM)
                    .build();
            userRepository.save(firstUser);
        }
    }
}
