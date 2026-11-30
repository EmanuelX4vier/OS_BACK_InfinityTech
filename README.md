# 🚀 InfinityTech OS — API de Ordens de Serviço

Core da API de gerenciamento de ordens de serviço da **InfinityTech**. Hoje a API cobre **autenticação, usuários, clientes, equipamentos e produtos (estoque)**; a entidade de Ordem de Serviço em si está no [roadmap](#-roadmap-e-limitações-conhecidas).

> **Status:** em desenvolvimento (projeto de teste/estudo).

## 📑 Sumário

- [Tecnologias](#-tecnologias)
- [Pré-requisitos](#-pré-requisitos)
- [Configuração](#️-configuração)
- [Como executar](#️-como-executar)
- [Arquitetura e estrutura de pastas](#-arquitetura-e-estrutura-de-pastas)
- [Modelo de dados](#-modelo-de-dados)
- [Autenticação e autorização](#-autenticação-e-autorização)
- [Endpoints](#-endpoints)
- [Tratamento de erros](#-tratamento-de-erros)
- [Testes](#-testes)
- [Roadmap e limitações conhecidas](#-roadmap-e-limitações-conhecidas)
- [Licença](#-licença)

## 🛠 Tecnologias

| Tecnologia | Uso |
|---|---|
| **Java 21** | Linguagem (LTS) |
| **Spring Boot 4.0.5** | Framework base (Spring MVC) |
| **Spring Security** | Autenticação stateless e autorização por role |
| **JWT (jjwt 0.11.5)** | Access token assinado com HS256 |
| **Spring Data JPA / Hibernate** | Persistência |
| **PostgreSQL** | Banco de dados |
| **Jakarta Validation** | Validação dos dados de entrada |
| **Lombok** | Redução de boilerplate |
| **Maven Wrapper** | Build (`mvnw` / `mvnw.cmd`), não precisa ter Maven instalado |
| **Docker** | Empacotamento da aplicação |

## 📋 Pré-requisitos

- JDK 21
- PostgreSQL acessível (local ou remoto) com um banco criado para a aplicação
- Docker (opcional, só para rodar em container)

## ⚙️ Configuração

A aplicação lê a configuração de **variáveis de ambiente**. Nunca versione valores reais; use um arquivo `.env` local (já ignorado pelo `.gitignore`) ou as variáveis de ambiente da sua IDE.

| Variável | Descrição | Exemplo |
|---|---|---|
| `DB_URL` | URL JDBC do PostgreSQL | `jdbc:postgresql://localhost:5432/os` |
| `DB_USER` | Usuário do banco | `postgres` |
| `DB_PASSWORD` | Senha do banco | `sua-senha` |
| `JWT_SECRET` | Segredo de assinatura do JWT. Mínimo de 32 caracteres | gere com `openssl rand -base64 48` |
| `EMAIL_FU` | E-mail do primeiro administrador | `admin@exemplo.com` |
| `SENHA_FU` | Senha do primeiro administrador | `uma-senha-forte` |
| `SPRING_PROFILES_ACTIVE` | Profile ativo (`dev` ou `prod`). Se omitido, usa `dev` | `prod` |

> `EMAIL_FU` e `SENHA_FU` não têm valor padrão: sem elas a aplicação não inicia (e o teste `contextLoads` também falha).

### Primeiro administrador

Na inicialização, se a tabela `users` estiver **vazia**, a classe `AdminBootstrap` cria um usuário `ADM` com o e-mail e a senha de `EMAIL_FU` / `SENHA_FU`. Use esse usuário para fazer login e cadastrar os demais pelo `POST /auth/register`.

> Use o e-mail do administrador **em letras minúsculas** (veja [limitações conhecidas](#-roadmap-e-limitações-conhecidas)).

### Profiles

| | `dev` (padrão) | `prod` |
|---|---|---|
| Schema (`ddl-auto`) | `update` | `update` |
| SQL no log | Sim | Não |
| Log do Spring Security | `TRACE` | `WARN` |
| `open-in-view` | Padrão do Spring (ativo) | Desativado |
| Docker Compose do Spring Boot | Desativado | Padrão |

## ▶️ Como executar

### Localmente

```bash
# 1. Garanta que o PostgreSQL está no ar e o banco criado
# 2. Exporte as variáveis de ambiente (ou configure-as na IDE)
export DB_URL=jdbc:postgresql://localhost:5432/os
export DB_USER=postgres
export DB_PASSWORD=sua-senha
export JWT_SECRET=$(openssl rand -base64 48)
export EMAIL_FU=admin@exemplo.com
export SENHA_FU=uma-senha-forte

# 3. Suba a aplicação
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

A API fica em `http://localhost:8080`.

### Gerando o JAR

```bash
./mvnw clean package -DskipTests
java -jar target/os-0.0.1-SNAPSHOT.jar
```

### Com Docker

O `Dockerfile` copia o JAR já compilado (`target/*.jar`), então gere o JAR antes:

```bash
./mvnw clean package -DskipTests
docker build -t os-back .
docker compose up -d
```

O `compose.yaml` sobe apenas a API (imagem `os-back`, porta `8080`) e lê as variáveis de um arquivo `.env` na raiz. **O PostgreSQL não faz parte do compose**: o `DB_URL` precisa apontar para um banco acessível de dentro do container (por exemplo `host.docker.internal` no Docker Desktop). Defina também `SPRING_PROFILES_ACTIVE=prod` no `.env`.

## 🏗 Arquitetura e estrutura de pastas

Arquitetura em **camadas**, com separação entre exposição HTTP, regra de negócio, persistência e DTOs:

1. **Controller**: endpoints e protocolo HTTP.
2. **Service**: regras de negócio (interface + implementação `Impl`).
3. **Repository**: acesso ao banco via Spring Data JPA.
4. **Mapper**: conversão entre entidades e DTOs.
5. **DTO**: contrato da API, sem expor as entidades.
6. **Exception**: tratamento global de erros.
7. **Security**: filtro JWT, serviço de tokens e regras de acesso.

```
src/main/java/com/infinity/os
├── OSApplication.java
├── config/          AdminBootstrap (cria o primeiro ADM)
├── controller/      AuthController, UserController, ClientController,
│                    EquipController, ProduController
├── dto/
│   ├── authdto/     LoginRequestDTO, AuthResponseDTO, AuthTokens
│   ├── userdto/     UserRequestDTO, UserResponseDTO
│   │   ├── pass/    UserPassChangeDTO, UserAdminResetPassDTO
│   │   └── update/  UserUpdateDTO
│   ├── clientdto/   ClientRequestDTO, ClientUpdateDTO, ClientResponseDTO
│   ├── equipdto/    EquipRequestDTO, EquipUpdateDTO, EquipResponseDTO
│   └── produdto/    ProduRequestDTO, ProduUpdateDTO, ProduResponseDTO
├── entity/          User, Client, Equip, Produ, RefreshToken
├── exception/       GlobalExceptionHandler + exceções de domínio
├── mapper/          UserMapper, ClientMapper, EquipMapper, ProduMapper
├── repository/      UserRepository, ClientRepository, EquipRepository,
│                    ProduRepository, RefreshTokenRepository
├── security/        SecurityConfig, JwtAuthenticationFilter, JwtService,
│                    CustomDetailsService, CustomUserDetails
├── service/         auth, user, client, equip, produ, refresh
└── types/           Functions, Status

src/main/resources
├── application.yaml        (profile padrão: dev)
├── application-dev.yaml
└── application-prod.yaml
```

## 🗃 Modelo de dados

```mermaid
erDiagram
    USERS ||--o{ REFRESH_TOKENS : possui
    CLIENTS ||--o{ EQUIPS : possui

    USERS {
        bigint id PK
        string nome
        string email UK
        string senha "hash BCrypt"
        string funcao "DEV, TEC, FIN, ADM"
        timestamp data_cadastro
    }
    REFRESH_TOKENS {
        bigint id PK
        string token UK "hash SHA-256"
        bigint user_id FK
        timestamp expires_at
        boolean revoked
        timestamp created_at
    }
    CLIENTS {
        bigint id PK
        string nome
        string telefone
        string endereco
        timestamp data_cadastro
    }
    EQUIPS {
        string serial PK
        bigint id_client FK
        string descricao
        string status
        timestamp data_cadastro
    }
    PRODUCTS {
        string codigo PK
        string nome
        string marca
        string status
        bigint quantidade
        decimal valor_de_compra
        decimal valor_de_venda
    }
```

**Enums**

- `Functions`: `DEV`, `TEC`, `FIN`, `ADM` (enviado exatamente em maiúsculas no JSON).
- `Status`: `ANDAMENTO`, `CONCLUIDO`, `AGUARDANDO`, `AUTORIZADO`, `DISPONIVEL`, `INDISPONIVEL` (aceito sem diferenciar maiúsculas/minúsculas).

As datas são devolvidas no formato `dd/MM/yyyy HH:mm:ss`.

## 🔐 Autenticação e autorização

A API é **stateless**. O acesso usa um *access token* JWT de curta duração e um *refresh token* em cookie.

| Token | Duração | Onde trafega |
|---|---|---|
| Access token (JWT, HS256) | 1 hora | Corpo da resposta; enviado no header `Authorization: Bearer <token>` |
| Refresh token (UUID opaco) | 7 dias | Cookie `refreshToken` (`HttpOnly`, `Secure`, `SameSite=Strict`) |

**Fluxo**

1. `POST /auth/login` valida e-mail e senha (BCrypt), devolve o access token no corpo e define o cookie do refresh token.
2. As demais requisições enviam `Authorization: Bearer <accessToken>`.
3. Com o access token expirado, `POST /auth/refresh` (com o cookie) devolve um novo access token e **rotaciona** o refresh token: o antigo é revogado e um novo é emitido.
4. `POST /auth/logout` revoga o refresh token e limpa o cookie.

**Detalhes de segurança**

- O refresh token é salvo no banco apenas como **hash SHA-256**.
- Cada login apaga os refresh tokens anteriores do usuário (uma sessão ativa por usuário).
- Tokens expirados são removidos por uma rotina agendada todo dia às 3h.
- O cookie é `Secure`: em ambiente local sem HTTPS, alguns clientes (curl, por exemplo) podem não reenviá-lo. Navegadores modernos costumam aceitar em `localhost`; o Postman também funciona.

### Controle de acesso atual

| Rota | Quem acessa |
|---|---|
| `POST /auth/login`, `/auth/refresh`, `/auth/logout` | Público |
| `POST /auth/register` | `ADM` |
| `PATCH /users/{id}/password/reset` | `ADM` |
| `DELETE /users/{id}/delete` | `ADM` |
| Demais rotas (`/users/me`, `GET /users/{id}`, `/clients`, `/equips`, `/products`) | Qualquer usuário autenticado |

Um usuário **não consegue alterar a própria função**: `PATCH /users/me` aceita apenas `nome` e `email`.

## 📡 Endpoints

Todas as rotas, exceto as marcadas como públicas, exigem `Authorization: Bearer <accessToken>`.

### Auth (`/auth`)

| Método | Rota | Descrição | Acesso |
|---|---|---|---|
| `POST` | `/auth/login` | Login. Body: `email`, `senha` | Público |
| `POST` | `/auth/refresh` | Renova o access token (usa o cookie) | Público |
| `POST` | `/auth/logout` | Revoga o refresh token e limpa o cookie | Público |
| `POST` | `/auth/register` | Cadastra funcionário. Body: `nome`, `email`, `senha` (mín. 6), `funcao` | `ADM` |

### Usuários (`/users`)

| Método | Rota | Descrição | Acesso |
|---|---|---|---|
| `GET` | `/users/{userId}` | Busca um usuário | Autenticado |
| `PATCH` | `/users/me` | Atualiza o próprio `nome` e/ou `email` | Autenticado |
| `PATCH` | `/users/me/password` | Troca a própria senha. Body: `senhaAtual`, `novaSenha`, `repetirNovaSenha` (204) | Autenticado |
| `PATCH` | `/users/{userId}/password/reset` | Redefine a senha de um usuário. Body: `novaSenha`, `repetirNovaSenha` (204) | `ADM` |
| `DELETE` | `/users/{userId}/delete` | Remove um usuário (204) | `ADM` |

### Clientes (`/clients`)

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/clients` | Cadastra cliente. Body: `nome`, `telefone`, `endereco` (201) |
| `GET` | `/clients/{clientId}` | Busca um cliente |
| `GET` | `/clients` | Lista paginada (padrão: 20 por página, ordenada por `nome`) |
| `PATCH` | `/clients/{clientId}` | Atualização parcial |
| `DELETE` | `/clients/{clientId}` | Remove o cliente (204) |

### Equipamentos (`/equips`)

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/equips` | Vincula um equipamento a um cliente. Body: `clientId`, `serial`, `descricao`, `status` (201) |
| `GET` | `/equips/{serial}` | Busca por número de série |
| `GET` | `/equips` | Lista paginada (padrão: 20 por página, ordenada por `serial`) |
| `PATCH` | `/equips/{serial}` | Atualiza `descricao` e/ou `status` |
| `DELETE` | `/equips/{serial}` | Remove o equipamento (204) |

### Produtos (`/products`)

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/products` | Cadastra produto. Body: `codigo`, `nome`, `marca`, `status`, `quantidade`, `valorDeCompra`, `valorDeVenda` (201) |
| `GET` | `/products/{codigo}` | Busca por código |
| `GET` | `/products` | Lista paginada (padrão: 20 por página, ordenada por `nome`) |
| `GET` | `/products/searchfor?termo=` | Busca por código, nome ou marca (sem termo, lista tudo) |
| `PATCH` | `/products/{codigo}` | Atualização parcial |
| `DELETE` | `/products/{codigo}` | Remove o produto (204) |

> Ao atualizar `quantidade`, o `status` é ajustado automaticamente: `0` vira `INDISPONIVEL`, qualquer outro valor vira `DISPONIVEL`.

### Paginação

As listagens aceitam os parâmetros padrão do Spring Data e devolvem um objeto `Page` (`content`, `totalElements`, `totalPages`, ...):

```
GET /clients?page=0&size=20&sort=nome,asc
```

### Exemplos

```bash
# Login (guarde o accessToken da resposta)
curl -i -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@exemplo.com","senha":"uma-senha-forte"}'

# Cadastrar um cliente
curl -X POST http://localhost:8080/clients \
  -H "Authorization: Bearer <accessToken>" \
  -H "Content-Type: application/json" \
  -d '{"nome":"Maria Silva","telefone":"83999999999","endereco":"Rua A, 10"}'

# Vincular um equipamento ao cliente 1
curl -X POST http://localhost:8080/equips \
  -H "Authorization: Bearer <accessToken>" \
  -H "Content-Type: application/json" \
  -d '{"clientId":1,"serial":"SN-0001","descricao":"Notebook Dell","status":"AGUARDANDO"}'

# Buscar produtos
curl "http://localhost:8080/products/searchfor?termo=cabo" \
  -H "Authorization: Bearer <accessToken>"
```

## ⚠️ Tratamento de erros

O `GlobalExceptionHandler` padroniza as respostas de erro:

| Situação | Status | Corpo |
|---|---|---|
| Validação dos campos | `400` | `{"campo": "mensagem"}` |
| Registro não encontrado (usuário, cliente, equipamento, produto) | `404` | `{"error": "mensagem"}` |
| Credenciais inválidas, token ausente, inválido, expirado ou revogado | `401` | `{"error": "mensagem"}` |
| E-mail já cadastrado | `409` | `{"error": "mensagem"}` |

## 🧪 Testes

Existe apenas o teste `OSApplicationTests.contextLoads`, que sobe o contexto da aplicação e, por isso, precisa do banco e das variáveis de ambiente descritas acima.

```bash
./mvnw test
```

## 🧭 Roadmap e limitações conhecidas

### Já implementado

- [x] CRUD de usuários, clientes, equipamentos e produtos
- [x] Login com JWT + refresh token rotativo em cookie
- [x] Perfis de acesso (`DEV`, `TEC`, `FIN`, `ADM`)
- [x] Troca de senha pelo próprio usuário e redefinição pelo ADM
- [x] Criação automática do primeiro administrador
- [x] Paginação e busca de produtos

### Próximos passos

- [ ] Entidade **Ordem de Serviço** (cliente, equipamento, técnico, itens usados, mão de obra, status e histórico)
- [ ] Autorização por perfil nas rotas de clientes, equipamentos e produtos
- [ ] Endpoint para o ADM alterar a função de um usuário, `GET /users/me` e listagem de usuários
- [ ] CORS configurado para o front-end
- [ ] Migrations com Flyway e `ddl-auto: validate` em produção
- [ ] Testes unitários e de integração
- [ ] Documentação OpenAPI/Swagger
- [ ] Separar o enum `Status` por domínio (equipamento, produto, ordem de serviço)

### Limitações conhecidas

- `GET /clients` e `GET /clients/{id}` devolvem sempre `equips: []`; a lista de equipamentos do cliente ainda não é preenchida.
- `POST /products` e `POST /equips` com um `codigo`/`serial` já existente **sobrescrevem** o registro em vez de retornar erro.
- Remover um usuário que já fez login, ou um cliente que possui equipamentos, falha por violação de integridade (erro 500).
- Em `prod`, `/auth/refresh` ainda precisa de ajuste de transação (acesso lazy ao usuário do token com `open-in-view` desativado).
- O e-mail não é normalizado para minúsculas no cadastro e na edição de perfil, mas o login busca em minúsculas. Cadastre e-mails sempre em minúsculas.
- Os DTOs de troca/redefinição de senha ainda não validam tamanho mínimo.

## 📄 Licença

Este projeto é de uso exclusivo e propriedade da InfinityTech.
Desenvolvido por **Emanuel Xavier / Hefesto** ⚡
