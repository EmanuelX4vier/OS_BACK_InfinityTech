package com.infinity.os.entity;

import com.infinity.os.types.Functions;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity //Diz ao banco que isto é uma tabela.
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id //Define que isto é a chave primária.
    @GeneratedValue(strategy = GenerationType.IDENTITY) //Diz ao banco que esse ID deve ser gerado automaticamente.
    private Long id;

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "senha", nullable = false)
    private String senha;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Functions funcao;

    @Column(name = "data_cadastro", nullable = false, updatable = false)
    private LocalDateTime dataCadastro;

    //Irá roda antes dos demais no banco.
    @PrePersist
    private void registrarCadastro() {
        this.dataCadastro = LocalDateTime.now();
        regularizarEmail();
    }

    @PreUpdate
    private void atualizarEmail() {
        regularizarEmail();
    }

    private void regularizarEmail() {
        this.email = this.email.toLowerCase().trim();
    }
}
