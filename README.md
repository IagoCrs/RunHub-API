# RunHub API

API RESTful desenvolvida para a gestão de eventos de corrida de rua, atletas e inscrições, aplicada ao domínio de Esportes e Atividades Físicas.

## Integrantes

- Iago Cardoso Rabello de Souza - https://github.com/IagoCrs
- Guilherme Rosa das Neves Borges da Silva - https://github.com/guiborgesilva
- Renan da Rosa de Oliveira - https://github.com/renanrdeoliveira

### Divisão do trabalho

Registrada conforme o histórico de commits e de pull requests do repositório.

| Integrante | O que fez |
|---|---|
| Iago | Criação do repositório. CRUD de atletas (pull request #1): DTOs, serviço, controller, validação de nome e e-mail e erro 409 para e-mail repetido. |
| Guilherme | CRUD de eventos (pull request #2): DTOs, serviço, controller, validação, paginação, filtro por cidade e ordenação. Documentação da seção de Eventos. |
| Renan | Base do projeto (configuração do Spring Boot e do banco H2, entidades, enums e repositories). Tratamento global de erros. CRUD de inscrições (pull request #3), com número de peito e regras de 404, 409 e 422. Carta-desafio de rate limiting (issue #4). Paginação da listagem de atletas. Documentação do README. |

A definição do tema, do domínio e do diagrama UML inicial foi feita em grupo.

## Problema

Organizadores de corridas de rua e assessorias esportivas enfrentam dificuldades operacionais ao controlar inscrições, limites de vagas por prova e atribuição de numeração de peito por meio de processos manuais ou planilhas isoladas. Esse cenário gera inconsistências nos cadastros, risco de duplicidade e falta de rastreabilidade nos resultados dos participantes.

A RunHub API centraliza essas operações em um serviço backend estruturado, garantindo integridade nos cadastros, controle automatizado de capacidade dos eventos e consulta padronizada de dados.

## Tecnologias

- Java 17
- Spring Boot 4.2.0 (Spring Web MVC)
- Spring Data JPA com Hibernate
- Bean Validation (validação dos dados de entrada)
- Banco de dados H2 (relacional, em memória)
- Maven (com o Maven Wrapper `mvnw`)

## Domínio da Aplicação

O sistema modela o fluxo operacional de eventos de corrida de rua por meio de três entidades principais:

- **Athlete (Atleta):** representa o participante cadastrado na plataforma, contendo informações de identificação, categoria técnica e ritmo médio (pace).
- **Event (Evento):** representa a prova esportiva, definindo título, cidade, data de realização, distância em quilômetros, limite máximo de participantes e status atual.
- **Registration (Inscrição):** estabelece o vínculo entre um atleta e um evento, controlando o número de peito gerado, o status da inscrição, a data de registro e o tempo final de conclusão da prova.

### Relacionamentos

- Um atleta pode ter várias inscrições (1:N).
- Um evento pode ter várias inscrições (1:N).
- Como a inscrição liga um atleta a um evento, na prática a relação entre atletas e eventos é N:N.
- Um mesmo atleta não pode se inscrever duas vezes no mesmo evento (restrição única no banco e regra no serviço).

## Diagrama UML

```mermaid
classDiagram
    class Athlete {
        +UUID id
        +String name
        +String email
        +LocalDate birthDate
        +String category
        +Double averagePace
        +LocalDateTime createdAt
    }

    class Event {
        +UUID id
        +String title
        +String city
        +LocalDateTime eventDate
        +Double distanceKm
        +Integer maxParticipants
        +EventStatus status
        +LocalDateTime createdAt
    }

    class Registration {
        +UUID id
        +Integer bibNumber
        +RegistrationStatus status
        +Duration finishTime
        +LocalDateTime registeredAt
    }

    Athlete "1" --> "0..*" Registration : realiza
    Event "1" --> "0..*" Registration : possui
```

Status possíveis:

- `EventStatus`: `OPEN`, `CLOSED`, `FINISHED`, `CANCELED`
- `RegistrationStatus`: `PENDING`, `CONFIRMED`, `CANCELED`, `COMPLETED`

## Arquitetura

O projeto é organizado em camadas, dentro do pacote `com.runhub`:

| Pasta | Função |
|---|---|
| `controller` | Recebe as requisições HTTP e devolve as respostas |
| `service` | Regras de negócio |
| `repository` | Acesso ao banco de dados (Spring Data JPA) |
| `model` | Entidades que viram tabelas |
| `dto` | Objetos de entrada (Request) e saída (Response) |
| `enums` | Status de eventos e inscrições |
| `exception` | Exceções e tratamento global de erros |
| `config` | Configuração do limite de requisições (carta-desafio) |

## Como rodar

Use o JDK 17 ou superior. Na raiz do projeto, rode `./mvnw spring-boot:run` (no Windows, `mvnw.cmd spring-boot:run`).

A API roda em `http://localhost:8080`.

### Banco de dados e variáveis de ambiente

O projeto usa o H2, um banco relacional com SQL que roda em memória, dentro da própria aplicação. Não é preciso instalar nem configurar nada, e não há variáveis de ambiente obrigatórias. As tabelas `athletes`, `events` e `registrations` são criadas automaticamente pelo Hibernate a partir das entidades. Os dados são apagados quando a aplicação para.

As configurações ficam em `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:h2:mem:runhubdb
spring.jpa.hibernate.ddl-auto=update
rate-limit.max-requests=5
rate-limit.window-seconds=60
```

## DTOs

Cada entidade tem DTOs de entrada e de saída, para a API não expor as tabelas diretamente.

| Entidade | Entrada | Saída |
|---|---|---|
| Athlete | `AthleteRequest` | `AthleteResponse` |
| Event | `EventRequest` | `EventResponse` |
| Registration | `RegistrationRequest` (criar) e `RegistrationUpdateRequest` (atualizar) | `RegistrationResponse` |

Campos de entrada:

- **AthleteRequest:** `name` e `email` (obrigatórios), `birthDate`, `category` e `averagePace`.
- **EventRequest:** `title`, `city`, `eventDate`, `distanceKm` e `maxParticipants` (todos obrigatórios).
- **RegistrationRequest:** `athleteId` e `eventId` (obrigatórios). O número de peito, o status e a data são gerados pelo sistema.
- **RegistrationUpdateRequest:** `status` (obrigatório) e `finishTime` (opcional, duração da prova).

Campos de saída:

- **AthleteResponse:** `id`, `name`, `email`, `birthDate`, `category`, `averagePace` e `createdAt`.
- **EventResponse:** `id`, `title`, `city`, `eventDate`, `distanceKm`, `maxParticipants`, `status` e `createdAt`.
- **RegistrationResponse:** `id`, `athleteId`, `athleteName`, `eventId`, `eventTitle`, `bibNumber`, `status`, `finishTime` e `registeredAt`.

## Validação e erros HTTP

Os dados de entrada são validados com Bean Validation. Os erros são tratados em um único lugar (`GlobalExceptionHandler`) e sempre devolvem o mesmo formato:

```json
{
  "timestamp": "2026-12-02T00:38:34.578",
  "status": 404,
  "error": "Not Found",
  "message": "Inscrição não encontrada",
  "details": null
}
```

| Código | Quando acontece |
|---|---|
| 200 | Consulta ou atualização bem-sucedida |
| 201 | Registro criado |
| 204 | Registro removido |
| 400 | Dados inválidos, campo obrigatório ausente ou formato incorreto |
| 404 | Atleta, evento ou inscrição não encontrado |
| 409 | E-mail de atleta repetido ou atleta já inscrito no evento |
| 422 | Evento lotado ou que não está aberto para inscrições |
| 429 | Limite de requisições excedido (carta-desafio) |
| 500 | Erro interno do servidor |

Exemplo de erro 400 (campos obrigatórios ausentes em `POST /registrations`):

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Dados inválidos",
  "details": [
    "eventId: O id do evento é obrigatório",
    "athleteId: O id do atleta é obrigatório"
  ]
}
```

## Paginação, filtros e ordenação

As listagens de atletas, eventos e inscrições são paginadas e aceitam estes parâmetros:

- `page`: número da página, começando em `0`.
- `size`: quantidade de itens por página (padrão: 10).
- `sort`: campo e direção, por exemplo `sort=name,asc`.

A resposta traz a lista em `content` e os dados da página (`totalElements`, `totalPages`, `number`, `size`).

| Listagem | Ordenação padrão | Filtro |
|---|---|---|
| `GET /athletes` | `name` | nenhum |
| `GET /events` | `eventDate` | `city` (aceita parte do nome) |
| `GET /registrations` | `registeredAt` | `eventId` |

Exemplos:

```http
GET http://localhost:8080/athletes?page=0&size=2&sort=name,asc
GET http://localhost:8080/events?city=Porto&page=0&size=5&sort=eventDate,desc
GET http://localhost:8080/registrations?eventId={id}&page=0&size=10&sort=bibNumber,asc
```

Exemplo de resposta de `GET /athletes?page=0&size=2&sort=name,asc` (resumida):

```json
{
  "content": [
    { "id": "...", "name": "Ana Souza", "email": "ana@email.com" },
    { "id": "...", "name": "Bruno Lima", "email": "bruno@email.com" }
  ],
  "totalElements": 3,
  "totalPages": 2,
  "number": 0,
  "size": 2
}
```

## Atletas

- `POST /athletes`: cadastra um atleta (`201`).
- `GET /athletes`: lista os atletas, paginada (`200`).
- `GET /athletes/{id}`: busca um atleta (`200`).
- `PUT /athletes/{id}`: atualiza um atleta (`200`).
- `DELETE /athletes/{id}`: exclui um atleta (`204`).

Exemplo de JSON para `POST` e `PUT`:

```json
{
  "name": "Maria Silva",
  "email": "maria@email.com",
  "birthDate": "1995-03-10",
  "category": "Adulto",
  "averagePace": 5.5
}
```

`name` e `email` são obrigatórios, e o e-mail precisa ser válido. Um e-mail já cadastrado retorna `409`. Um atleta que não existe retorna `404`.

## Eventos

- `POST /events`: cadastra um evento (`201`).
- `GET /events`: lista os eventos (`200`).
- `GET /events/{id}`: busca um evento (`200`).
- `PUT /events/{id}`: atualiza um evento (`200`).
- `DELETE /events/{id}`: exclui um evento (`204`).

Exemplo de listagem no Postman:

```http
GET http://localhost:8080/events?city=Porto&page=0&size=5&sort=eventDate,desc
```

O filtro `city` é opcional e aceita parte do nome. A página começa em `0`. Por padrão, são 10 eventos por página, da data mais antiga para a mais recente.

No `POST` e no `PUT`, envie este JSON com `Content-Type: application/json`.

```json
{
  "title": "Corrida da Orla",
  "city": "Porto Alegre",
  "eventDate": "2027-04-18T08:00:00",
  "distanceKm": 5.0,
  "maxParticipants": 200
}
```

Todos os campos são obrigatórios. A distância e o limite de participantes precisam ser maiores que zero.

O evento começa com status `OPEN`. Use o `id` da resposta do cadastro nas rotas com `{id}`. Um evento que não existe retorna `404`. Tentar excluir um evento com inscrições retorna `409`.

## Inscrições

- `POST /registrations`: cria uma inscrição (`201`).
- `GET /registrations`: lista as inscrições, paginada, com filtro opcional por evento (`200`).
- `GET /registrations/{id}`: busca uma inscrição (`200`).
- `PUT /registrations/{id}`: atualiza o status e o tempo de prova (`200`).
- `DELETE /registrations/{id}`: remove uma inscrição (`204`).

Exemplo de `POST /registrations`:

```json
{
  "athleteId": "id-do-atleta",
  "eventId": "id-do-evento"
}
```

Resposta (`201`):

```json
{
  "id": "...",
  "athleteId": "...",
  "athleteName": "Maria Silva",
  "eventId": "...",
  "eventTitle": "Corrida da Orla",
  "bibNumber": 1,
  "status": "PENDING",
  "finishTime": null,
  "registeredAt": "2026-12-02T00:20:23"
}
```

### Regras de negócio

| Situação | Código |
|---|---|
| Atleta ou evento não encontrado | 404 |
| Atleta já inscrito no mesmo evento | 409 |
| Evento que não está aberto (status diferente de `OPEN`) | 422 |
| Evento lotado (atingiu o máximo de participantes) | 422 |
| Campo obrigatório ausente ou formato inválido | 400 |

O número de peito é sequencial dentro de cada evento: o maior número já usado no evento mais 1.

## Carta-desafio: Rate limiting

Issue: #4

### História de usuário

Como organizador de uma corrida de rua, quero limitar quantas inscrições um mesmo cliente (IP) pode enviar em um curto intervalo, para que a abertura das vagas não derrube a API nem permita que um script ocupe o evento inteiro.

### Critérios de aceite

1. O `POST /registrations` aplica um limite por cliente (IP). Ao exceder, responde `429 Too Many Requests` com o cabeçalho `Retry-After`.
2. Requisições `GET` não são bloqueadas, e um cliente que estourou o limite não afeta o limite dos demais.
3. O limite e a janela de tempo são configuráveis (ex.: 5 requisições por minuto) e o contador volta ao normal depois do intervalo.

### Implementação

- **`RateLimitInterceptor`** (pacote `config`): interceptor do Spring que confere cada requisição antes de ela chegar ao controller. Só conta requisições `POST`. Cada IP tem um contador com janela fixa, que começa na primeira requisição e zera quando a janela termina.
- **`WebConfig`** (pacote `config`): registra o interceptor somente no caminho `/registrations`. As demais rotas não são limitadas.
- **`RateLimitExceededException`** (pacote `exception`): exceção lançada quando o limite é ultrapassado.
- **`GlobalExceptionHandler`**: transforma essa exceção em resposta `429` com o cabeçalho `Retry-After`.
- O IP do cliente vem do cabeçalho `X-Forwarded-For`, quando existe, e senão do endereço da conexão.

Nenhuma entidade nova foi criada: a carta altera a API existente.

### Configuração

No `application.properties`:

```properties
rate-limit.max-requests=5
rate-limit.window-seconds=60
```

### Endpoints afetados

- `POST /registrations`: limitado.
- `GET /registrations` e `GET /events/{id}`: continuam livres.

### Como testar

Com a aplicação rodando e um evento criado (guarde o `id` na variável `EVENTO`):

```bash
for i in 1 2 3 4 5 6 7; do
  A=$(curl -s -X POST localhost:8080/athletes -H "Content-Type: application/json" \
    -d "{\"name\":\"Atleta $i\",\"email\":\"atleta$i@email.com\"}" | jq -r .id)
  curl -s -o /dev/null -w "Inscricao $i: HTTP %{http_code}\n" -X POST localhost:8080/registrations \
    -H "Content-Type: application/json" -d "{\"athleteId\":\"$A\",\"eventId\":\"$EVENTO\"}"
done
```

Resultado esperado: as inscrições 1 a 5 retornam `201`, e a 6 e a 7 retornam `429`.

Resposta do bloqueio:

```
HTTP/1.1 429
Retry-After: 60

{"status":429,"error":"Too Many Requests","message":"Limite de requisições excedido. Tente novamente em 60 segundos","details":null}
```

Com o cliente bloqueado, `GET /registrations` e `GET /events/{id}` continuam retornando `200`. Um segundo cliente (cabeçalho `X-Forwarded-For` diferente) não é bloqueado. Depois de 60 segundos, o cliente volta a ser aceito.

### Limitação

O contador fica na memória de uma única instância da aplicação. Com várias instâncias rodando ao mesmo tempo, cada uma teria o seu contador, e seria necessário um Redis ou um gateway para compartilhar o limite.