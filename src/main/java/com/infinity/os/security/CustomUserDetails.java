package com.infinity.os.security;

import com.infinity.os.types.Functions;
import lombok.Getter;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import java.util.Collection;
import java.util.List;
import com.infinity.os.entity.User;

@Getter
public class CustomUserDetails implements UserDetails {
    //UserDetails representa o usuário e suas informações.
    //Esse vai servir para pegar informações do SpringSecurity.

    private Long id;
    private String email;
    private String senha;
    private Functions funcao;

    public CustomUserDetails (User user) {
        this.id = user.getId();
        this.email = user.getEmail();
        this.senha = user.getSenha();
        this.funcao = user.getFuncao();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + this.funcao.name()));
    }

    @Override
    public @Nullable String getPassword() {
        return this.senha;
    }

    @Override
    public String getUsername() {
        return this.email;
    }
}
