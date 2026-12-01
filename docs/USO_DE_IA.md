# 🤖 Declaração e Registro de Uso de Inteligência Artificial

Em conformidade com a transparência acadêmica exigida na disciplina **Análise e Projeto de Sistemas (UFPB — 2026.2)**, a **Equipe 02 (Letícia da Costa Marreiro e Emanuel Xavier)** registra abaixo as ferramentas de Inteligência Artificial utilizadas como apoio durante o desenvolvimento, refatoração e validação do projeto **InfinityTech OS**, bem como as decisões críticas tomadas pela equipe.

---

## 1. Ferramentas Utilizadas
- **Claude (Anthropic):** Apoio na estruturação inicial dos pacotes de padrões GoF (`pattern.strategy`, `pattern.factory`, `pattern.observer`, `pattern.facade`) e na geração de casos de teste unitários em JUnit 5 + Mockito.
- **Google Gemini:** Apoio na revisão de coerência arquitetural, diagnóstico de estrutura de diretórios Maven (`src/main` vs. `src/test`), elaboração dos diagramas Mermaid e consolidação da documentação técnica final.

---

## 2. Registro das 3 Interações Mais Relevantes e Decisões da Equipe

### Interação 1 — Escolha e Aplicação dos Padrões GoF no Módulo de OS
- **Objetivo / Prompt resumido:** Identificar onde aplicar padrões comportamentais, criacionais e estruturais para resolver regras reais do domínio de Ordem de Serviço (alçadas de orçamento, tipos de itens e fechamento transacional) sem criar abstrações artificiais.
- **Resposta / Sugestão da IA:** Propôs separar o cálculo de orçamento em `OrcamentoStrategy`, a criação de itens em `OrderServiceItemFactory` e o fechamento em `OrderClosingFacade` + `OrderCompletionPublisher`.
- **O que a equipe aceitou, ajustou ou rejeitou:**
  - *Aceito:* A estruturação dos quatro padrões e o isolamento de falhas no `OrderCompletionPublisher`.
  - *Ajustado pela equipe:* Adaptamos os nomes das entidades, enums (`Functions`, `OrderStatus`, `OrderServiceItemType`) e métodos de repositório (`findByIdForUpdate`) para respeitar integralmente o modelo de dados já existente no banco PostgreSQL da equipe.

### Interação 2 — Construção de Testes Unitários 100% em Memória (Sem Banco Ativo)
- **Objetivo / Prompt resumido:** Criar uma suíte de testes automatizados capaz de validar toda a máquina de estados, permissões por perfil e padrões GoF via `./mvnw test` sem depender de uma instância PostgreSQL rodando.
- **Resposta / Sugestão da IA:** Gerou classes de teste com `@ExtendWith(MockitoExtension.class)` mockando repositórios JPA (`OrderServiceRepository`, `OrderServiceItemRepository`, `ProduRepository`, `UserRepository`) e simulando autenticação via `SecurityContextHolder`.
- **O que a equipe aceitou, ajustou ou rejeitou:**
  - *Aceito:* Os 45 cenários de teste unitário cobrindo caminhos felizes, valores de fronteira (R$ 500,00 vs. R$ 500,01), negação de acesso por perfil e idempotência.
  - *Corrigido pela equipe:* Durante a integração no IntelliJ, identificamos que `OrderServiceManagerImpl` havia sido duplicado no pacote `src/test/.../service`; corrigimos a alocação dos arquivos entre `src/main` e `src/test` e validamos os 45 testes verdes no Maven.

### Interação 3 — Documentação Técnica e Rastreabilidade para Entrega Final
- **Objetivo / Prompt resumido:** Organizar o `README.md`, o diagrama de classes UML em Mermaid, a matriz de rastreabilidade (Requisitos × Código × Testes) e os ADRs alinhados aos critérios de avaliação da disciplina.
- **Resposta / Sugestão da IA:** Estruturou os templates de documentação na pasta `docs/` conectando cada regra de negócio (`RN01` a `RN07`) às classes e métodos reais do repositório.
- **O que a equipe aceitou, ajustou ou rejeitou:**
  - *Revisado pela equipe:* Conferimos cada assinatura de método, rota HTTP, nome de classe de teste e composição oficial da equipe (**Letícia da Costa Marreiro** e **Emanuel Xavier**) antes do commit final no GitHub.

---

## 3. Termo de Responsabilidade Acadêmica
Declaramos que todo o código-fonte, testes automatizados e artefatos documentais presentes neste repositório foram **compreendidos, executados, depurados e validados pela equipe**, assumindo integral autoria e responsabilidade técnica pela entrega apresentada.