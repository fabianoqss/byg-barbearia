# BYG Barbearia — Sistema de agendamento

Sistema web de agendamento online para a **BYG Barbearia**. O cliente escolhe o serviço, o barbeiro e o horário pelo site; o horário aparece no Google Agenda do barbeiro e o cliente recebe confirmação e lembrete pelo WhatsApp.

> **Status:** em desenvolvimento (v1).

## Funcionalidades

**v1**
- Agendamento em três passos: serviço → barbeiro → horário
- Bloqueio de conflito de horário, garantido também por constraint no banco
- Painel do barbeiro com a agenda do dia
- Sincronização com o Google Agenda do barbeiro (criar, atualizar e cancelar eventos)
- Login único para cliente e barbeiro, por e-mail ou telefone, com opção "Continuar com Google" e agendamento sem cadastro

**v2**
- Confirmação e lembrete automáticos pelo WhatsApp (Cloud API oficial da Meta)

## Stack

| Camada | Tecnologia |
|---|---|
| Back-end | Java 25, Spring Boot 4, Spring Data JPA, Spring Security |
| Front-end | Angular |
| Banco de dados | PostgreSQL, migrations com Flyway |
| Integrações | Google Calendar API (OAuth), WhatsApp Cloud API |
| Infraestrutura | Docker Compose em VPS: aplicação + PostgreSQL + Caddy (HTTPS automático) |

## Arquitetura

O back-end é um **monolito** organizado em **pacotes por funcionalidade**: um único projeto Spring, empacotado em um único `.jar`. A escolha evita a complexidade operacional de microsserviços (o sistema atende uma barbearia e roda em uma VPS) e mantém a estrutura simples, sem camadas de modularização que o tamanho do projeto não pede.

```
br.com.byg.barbershop
├── offering      serviços oferecidos (corte, barba…)
├── appointment   agendamentos, horários disponíveis e regra de conflito
├── customer
├── barber
├── security      login por sessão
├── notification  WhatsApp e lembretes agendados
├── calendar      integração com o Google Calendar
└── common        tratamento global de erros
```

Cada pacote se divide por camada (`controllers`, `dto`, `entities`, `repositories`, `services`).

### Integrações por eventos

```mermaid
flowchart LR
    A[appointment] -- AppointmentCreated / AppointmentCancelled --> N[notification]
    A -- AppointmentCreated / AppointmentCancelled --> C[calendar]
    N --> W[WhatsApp Cloud API]
    C --> G[Google Calendar API]
```

O pacote `appointment` não conhece quem reage aos seus eventos. `notification` e `calendar` escutam com `@TransactionalEventListener` após o commit, de forma assíncrona, então uma falha no WhatsApp ou no Google não desfaz o agendamento. Cada integração registra o que já processou, e uma tarefa agendada reprocessa o que falhou.

## API

O contrato HTTP (endpoints, JSON, erros, CSRF e sessão) está em [`docs/api.md`](docs/api.md).

## Estrutura do repositório

```
byg/
├── backend/    projeto Spring Boot
├── frontend/   projeto Angular
├── docs/       contrato da API
└── infra/      Docker Compose, Caddy e exemplo de variáveis de ambiente
```

## Como executar o back-end

Pré-requisitos: JDK 25 e Docker com Compose.

1. Crie o arquivo de variáveis a partir do exemplo e troque a senha do banco e a chave do remember-me (`openssl rand -base64 48`):

   ```bash
   cp infra/.env.example infra/.env
   ```

2. Suba o PostgreSQL de desenvolvimento (escuta só em `127.0.0.1`):

   ```bash
   docker compose -f infra/docker-compose.yml --env-file infra/.env up -d --wait
   ```

3. Rode a aplicação com as variáveis carregadas e o perfil `dev`:

   ```bash
   set -a; . infra/.env; set +a
   cd backend
   ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
   ```

### Dados fictícios de desenvolvimento

O perfil `dev` inclui `db/dev` nas locations do Flyway, que aplica as migrations repetíveis `R__seed_dev_*.sql` depois das versionadas. Elas criam usuários fictícios (domínio `example.com`) e não rodam fora do perfil `dev`. Com esses barbeiros cadastrados, o barbeiro inicial (`BYG_BARBER_*`) não é criado.

| Perfil | Quantidade | Login (e-mail ou telefone) | Senha |
|---|---|---|---|
| Barbeiro | 3 | `rafael.moreira@example.com`, `lucas.andrade@example.com`, `diego.carvalho@example.com` (`11900000001` a `11900000003`) | `barbeiro123` |
| Cliente | 10 | `ana.lima@example.com`, `bruno.teixeira@example.com` … (`11910000001` a `11910000010`) | `cliente123` |

Depois de usar o perfil `dev`, rode sempre com ele nesse banco: sem ele o Flyway não encontra as migrations do seed já aplicadas e recusa subir. Para voltar a um banco limpo, use `docker compose -f infra/docker-compose.yml down -v`.

| Variável | Uso |
|---|---|
| `BYG_DB_NAME`, `BYG_DB_USERNAME`, `BYG_DB_PASSWORD`, `BYG_DB_PORT` | Criação do banco no contêiner PostgreSQL |
| `BYG_DB_URL` | URL JDBC usada pela aplicação |
| `BYG_REMEMBER_ME_KEY` | Chave do cookie de remember-me (string aleatória longa) |
| `BYG_COOKIE_SECURE` | `true` por padrão; `false` só em desenvolvimento sem HTTPS |
| `BYG_BARBER_NAME`, `BYG_BARBER_EMAIL`, `BYG_BARBER_PHONE`, `BYG_BARBER_CPF`, `BYG_BARBER_BIRTH_DATE` (`AAAA-MM-DD`), `BYG_BARBER_PASSWORD` | Barbeiro inicial, criado na subida apenas se a tabela `barber` estiver vazia |

O barbeiro inicial passa pela mesma validação e pelo mesmo hash de senha do cadastro; se a configuração for inválida, a aplicação não sobe. Depois da primeira subida, remova `BYG_BARBER_PASSWORD` do ambiente. Valores com espaço devem ficar entre aspas no `.env`.

Testes (usam Testcontainers, então o Docker precisa estar rodando):

```bash
cd backend
./mvnw test
```

## Configuração e segurança

- Credenciais (banco, Google OAuth, WhatsApp) são lidas de **variáveis de ambiente**; nenhum segredo é versionado.
- O `.gitignore` da raiz bloqueia `.env`, chaves privadas e arquivos de credenciais OAuth.
- O esquema do banco é controlado apenas por migrations Flyway (`ddl-auto=validate`); migrations já aplicadas nunca são editadas.
- O WhatsApp usa somente a API oficial da Meta, com templates de utilidade aprovados.

## Identidade visual

Interface em tema escuro (preto, prata e branco, sem gradientes), com as fontes **Oswald** nos títulos e **Inter** no texto, e alvos de toque de no mínimo 44 px para uso confortável no celular.
