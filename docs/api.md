# API do BYG Barbearia

Base: `/api`. JSON com nomes em inglês. Datas e horas em ISO-8601. O fuso da barbearia é `America/Recife` (UTC-3, sem horário de verão).

## Convenções

- **Sessão por cookie.** O login devolve o cookie de sessão (e `remember-me` quando pedido). O front chama a API pela mesma origem (proxy do `ng serve` em dev, Caddy em produção).
- **CSRF.** Toda requisição que altera estado (`POST`, `PUT`, `PATCH`, `DELETE`) envia o cabeçalho `X-XSRF-TOKEN` com o valor do cookie `XSRF-TOKEN`. O `HttpClient` do Angular faz isso sozinho para URLs relativas. O cookie é emitido na primeira resposta da API (por exemplo, `GET /api/auth/me`).
- **Erros** seguem `application/problem+json`:

  ```json
  { "title": "Conflito", "status": 409, "detail": "Esse horário não está mais disponível com esse barbeiro." }
  ```

  Erros de validação (`400`) trazem também `errors: [{ "field": "phone", "message": "..." }]`. O `detail` já vem em português e pode ser exibido ao usuário.

| Status | Significado |
|---|---|
| 400 | Dados inválidos (`errors` por campo) |
| 401 | Não autenticado |
| 403 | Autenticado sem permissão, ou CSRF ausente |
| 404 | Recurso inexistente (ou de outro cliente) |
| 409 | Conflito: horário ocupado, cadastro duplicado |
| 422 | Regra de negócio: horário fora do expediente |

## Autenticação

| Método e rota | Acesso | Corpo | Resposta |
|---|---|---|---|
| `POST /api/auth/login` | público | `application/x-www-form-urlencoded`: `username` (e-mail ou telefone só com dígitos), `password`, `remember-me` (`true`/`false`) | `200` `AuthenticatedUser`; `401` com `detail` |
| `POST /api/auth/logout` | autenticado | vazio | `204` |
| `GET /api/auth/me` | autenticado | | `200` `AuthenticatedUser`; `401` se não houver sessão |

```json
AuthenticatedUser = { "id": 1, "name": "Rafael Moreira", "email": "rafael.moreira@example.com", "role": "BARBER" }
```

`role` é `CUSTOMER` ou `BARBER`. Depois do login, cliente vai para a área do cliente e barbeiro para o painel.

## Clientes

| Método e rota | Acesso | Corpo | Resposta |
|---|---|---|---|
| `POST /api/customers` | público | `{ "name", "email", "phone", "password" }` | `201` `{ "id", "name", "email", "phone" }`; `409` se e-mail ou telefone já existem |

Regras: `name` até 100 caracteres; `email` válido; `phone` com DDD, só dígitos, 10 ou 11; `password` de 8 a 72 caracteres. O cadastro não faz login: em seguida o front chama `POST /api/auth/login`.

## Serviços

| Método e rota | Acesso | Resposta |
|---|---|---|
| `GET /api/offerings` | público | `200` `Offering[]` ativos, por nome |
| `POST /api/offerings` | barbeiro | `201` `Offering` |
| `PUT /api/offerings/{id}` | barbeiro | `200` `Offering` |
| `DELETE /api/offerings/{id}` | barbeiro | `204` (desativa) |

```json
Offering = { "id": 3, "name": "Cabelo + Barba", "durationMinutes": 60, "price": 80.00 }
```

Corpo de `POST`/`PUT`: `{ "name", "durationMinutes" (5 a 480), "price" (>= 0, 2 casas) }`.

## Barbeiros

| Método e rota | Acesso | Resposta |
|---|---|---|
| `GET /api/barbers` | público | `200` `[{ "id": 1, "name": "Rafael Moreira" }]`, por nome |
| `POST /api/barbers` | barbeiro | `201` (cadastro de barbeiro) |

## Horário de funcionamento

| Método e rota | Acesso | Resposta |
|---|---|---|
| `GET /api/business-hours` | público | `200` `BusinessHours` |

```json
BusinessHours = {
  "timeZone": "America/Recife",
  "slotMinutes": 30,
  "bookingWindowDays": 30,
  "days": [
    { "dayOfWeek": "MONDAY", "opensAt": "08:00", "closesAt": "18:00" }
  ],
  "breaks": [ { "startsAt": "12:00", "endsAt": "13:00" } ]
}
```

`days` lista só os dias abertos (`MONDAY` … `SUNDAY`). `breaks` vale para todos os dias abertos. É a fonte única do horário exibido no site.

## Horários disponíveis

| Método e rota | Acesso | Resposta |
|---|---|---|
| `GET /api/barbers/{barberId}/availability?date=2026-12-03&offeringId=3` | público | `200` `Availability`; `404` barbeiro ou serviço inexistente |

```json
Availability = {
  "date": "2026-12-03",
  "barberId": 1,
  "offeringId": 3,
  "slots": [
    { "startAt": "2026-12-03T08:00:00-03:00", "time": "08:00" },
    { "startAt": "2026-12-03T08:30:00-03:00", "time": "08:30" }
  ]
}
```

Um horário aparece só se o serviço inteiro (início + duração) cabe no expediente, não cruza o intervalo, não se sobrepõe a outro agendamento do barbeiro e começa no futuro. Dia fechado, passado ou além de `bookingWindowDays` devolve `slots: []`. Exemplo: com Cabelo + Barba (60 min) marcado às 15:00, o 15:30 some da lista e o próximo livre é 16:00.

## Agendamentos

| Método e rota | Acesso | Corpo | Resposta |
|---|---|---|---|
| `POST /api/appointments` | cliente | `{ "barberId": 1, "offeringId": 3, "startAt": "2026-12-03T15:00:00-03:00" }` | `201` `Appointment`; `409` horário ocupado ou cliente já tem agendamento no horário; `422` fora do expediente |
| `GET /api/appointments/me` | cliente | | `200` `Appointment[]`, mais recentes primeiro |
| `PATCH /api/appointments/{id}/cancel` | cliente dono ou barbeiro | vazio | `204`; `409` se já começou; `404` se não existe ou é de outro cliente |
| `GET /api/appointments/barber?date=2026-12-03` | barbeiro | | `200` `BarberAppointment[]` do barbeiro logado no dia, por horário |

```json
Appointment = {
  "id": 1, "barberId": 1, "barberName": "Rafael Moreira",
  "offeringName": "Cabelo + Barba", "price": 80.00,
  "startAt": "2026-12-03T18:00:00Z", "endAt": "2026-12-03T19:00:00Z",
  "status": "SCHEDULED"
}

BarberAppointment = {
  "id": 1, "customerName": "Ana Beatriz Lima", "customerPhone": "11910000001",
  "offeringName": "Cabelo + Barba", "price": 80.00,
  "startAt": "2026-12-03T18:00:00Z", "endAt": "2026-12-03T19:00:00Z",
  "status": "SCHEDULED"
}
```

`status` é `SCHEDULED` ou `CANCELLED`. `startAt`/`endAt` das respostas vêm em UTC (`Z`); o front exibe no fuso da barbearia. O `startAt` enviado no `POST` deve ser exatamente um `startAt` devolvido pela disponibilidade.

## Notificações

| Método e rota | Acesso | Corpo | Resposta |
|---|---|---|---|
| `POST /api/notification-channels/telegram` | autenticado (cliente ou barbeiro) | `{ "token": "<43 caracteres base64url>" }` | `204` vinculado; `400` código malformado; `422` código inválido ou expirado |

O bot do Telegram responde a qualquer mensagem com o link `<site>/agendar?vincular=<token>`. O front guarda o `token`, e assim que houver usuário logado chama esta rota. Depois disso o chat recebe:

| Quem | Quando |
|---|---|
| Cliente | Confirmação ao agendar; lembrete 1 hora antes; aviso de cancelamento |
| Barbeiro | Novo agendamento e cancelamento na agenda dele |

Vincular de novo troca o chat da conta; um chat só fica vinculado a uma conta.
