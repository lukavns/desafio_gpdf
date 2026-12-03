# Catálogo e Pedidos

Implementação do desafio técnico da GPDF ([enunciado original](https://github.com/rostandsantos/desafio_gpdf)): catálogo de produtos, carrinho, pedidos com baixa de estoque e consulta de CEP.

- `backend/`: API REST em Java 17 + Spring Boot 4, Spring Security (HTTP Basic + BCrypt), Spring Data JPA, Flyway e MySQL 8.4.
- `frontend/`: Vue 3 + TypeScript + Vite.
- `docker-compose.yml`: MySQL, backend e frontend.

## Rodando com Docker

Pré-requisitos: Docker e Docker Compose.

```bash
docker compose up -d --build
```

| Serviço  | Endereço                |
|----------|-------------------------|
| Frontend | http://localhost:5173   |
| API      | http://localhost:8080   |
| MySQL    | localhost:3307          |

As migrations do Flyway criam as tabelas e os dados de demonstração na primeira subida. Para zerar o banco:

```bash
docker compose down -v
```

As portas e credenciais do banco podem ser trocadas copiando `.env.example` para `.env`.

## Rodando sem Docker

Pré-requisitos: Java 17+, Node 20+ e um MySQL 8 rodando.

```sql
CREATE DATABASE catalog;
CREATE USER 'catalog'@'%' IDENTIFIED BY 'catalog';
GRANT ALL ON catalog.* TO 'catalog'@'%';
```

Backend (porta 8080):

```bash
cd backend
./mvnw spring-boot:run
```

Frontend (porta 5173):

```bash
cd frontend
npm install
npm run dev
```

Se quiser só o banco via Docker: `docker compose up -d mysql` e rode o backend com `DB_URL=jdbc:mysql://localhost:3307/catalog`.

### Variáveis de ambiente

Backend:

| Variável               | Padrão                                | Uso                                   |
|------------------------|---------------------------------------|---------------------------------------|
| `DB_URL`               | `jdbc:mysql://localhost:3306/catalog` | URL JDBC do MySQL                     |
| `DB_USERNAME`          | `catalog`                             | Usuário do banco                      |
| `DB_PASSWORD`          | `catalog`                             | Senha do banco                        |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173`               | Origens liberadas, separadas por vírgula |
| `CEP_API_URL`          | `https://viacep.com.br/ws`            | Provedor de CEP                       |
| `CEP_API_CONNECT_TIMEOUT` / `CEP_API_READ_TIMEOUT` | `2s` / `3s` | Timeouts da chamada externa   |

Frontend: `VITE_API_URL` (padrão `http://localhost:8080`), veja `frontend/.env.example`.

## Usuários de demonstração

Criados pela migration `V4__seed_demo_data.sql`, com senhas em BCrypt. A tela de login tem atalhos para preencher cada um.

| Usuário | Senha        | Perfil  |
|---------|--------------|---------|
| `admin` | `admin123`   | ADMIN   |
| `maria` | `cliente123` | CLIENT  |
| `joao`  | `cliente123` | CLIENT  |

Não existe cadastro nem recuperação de senha, como pedido no enunciado.

## Autenticação

HTTP Basic, sem sessão no servidor (`STATELESS`). O frontend valida as credenciais chamando `GET /api/auth/me` e guarda o header no `sessionStorage` da aba; fechar a aba ou clicar em Sair descarta.

Respostas `401` e `403` vêm em JSON e **sem** o header `WWW-Authenticate`, para o navegador não abrir aquele popup nativo de login quando a senha está errada.

## Endpoints

| Método | Rota                         | Acesso          | Descrição |
|--------|------------------------------|-----------------|-----------|
| GET    | `/api/products`              | público         | Produtos ativos. ADMIN pode passar `?includeInactive=true` |
| GET    | `/api/products/{id}`         | público         | Detalhe de um produto |
| POST   | `/api/products`              | ADMIN           | Cria produto |
| PUT    | `/api/products/{id}`         | ADMIN           | Atualiza nome, descrição, preço, estoque, imagem e `active` |
| DELETE | `/api/products/{id}`         | ADMIN           | Desativa o produto (não apaga, os pedidos antigos continuam apontando para ele) |
| POST   | `/api/orders`                | CLIENT          | Cria pedido |
| GET    | `/api/orders`                | CLIENT / ADMIN  | CLIENT vê os próprios, ADMIN vê todos |
| GET    | `/api/orders/{id}`           | CLIENT / ADMIN  | CLIENT recebe `403` se o pedido for de outro cliente |
| GET    | `/api/addresses/cep/{cep}`   | autenticado     | Consulta o CEP no ViaCEP |
| GET    | `/api/auth/me`               | autenticado     | Usuário logado |

Erros seguem sempre o mesmo formato:

```json
{
  "timestamp": "2026-12-03T14:12:17.197",
  "status": 409,
  "error": "Conflict",
  "message": "Estoque insuficiente: Cookie de pistache (disponível: 3, pedido: 50)",
  "fieldErrors": null
}
```

`fieldErrors` vem preenchido nos `400` de validação, com o caminho do campo (`items[0].quantity`, `address.number`...).

### Exemplos

```bash
# catálogo
curl http://localhost:8080/api/products

# 401 sem login e 403 com cliente
curl -i -X POST http://localhost:8080/api/products -H 'Content-Type: application/json' -d '{"name":"X","price":1,"stock":1}'
curl -i -u maria:cliente123 -X POST http://localhost:8080/api/products -H 'Content-Type: application/json' -d '{"name":"X","price":1,"stock":1}'

# admin cria produto
curl -u admin:admin123 -X POST http://localhost:8080/api/products -H 'Content-Type: application/json' \
  -d '{"name":"Cookie de aveia","description":"Com passas","price":9.90,"stock":12}'

# pedido só com CEP + número: o backend completa o endereço
curl -u maria:cliente123 -X POST http://localhost:8080/api/orders -H 'Content-Type: application/json' -d '{
  "items": [{ "productId": 1, "quantity": 2 }, { "productId": 3, "quantity": 1 }],
  "address": { "cep": "01001000", "number": "100", "complement": "Apto 12" },
  "paymentMethod": "PIX"
}'

# pedido com endereço manual (CEP inexistente ou ViaCEP fora do ar)
curl -u maria:cliente123 -X POST http://localhost:8080/api/orders -H 'Content-Type: application/json' -d '{
  "items": [{ "productId": 1, "quantity": 1 }],
  "address": { "cep": "99999999", "street": "Rua Fictícia", "number": "42", "neighborhood": "Centro", "city": "Maceió", "state": "AL" },
  "paymentMethod": "CASH"
}'

# consulta de CEP
curl -u maria:cliente123 http://localhost:8080/api/addresses/cep/01001000
```

## Decisões técnicas

**Preço e total.** O pedido recebe só `productId` e `quantity`. Preço unitário, subtotal e total são calculados com o preço do banco no momento do pedido e gravados em `order_items`. Campos extras como `price` ou `total` são ignorados pelo Jackson.

**Validação antes de mexer no estoque.** Itens repetidos são somados, depois o serviço confere se todos os produtos existem e estão ativos e se há estoque para todos. Se algo falhar, a resposta lista todos os itens com problema de uma vez (`400` para produto inválido, `409` para estoque).

**Atomicidade e concorrência.** Tudo roda em uma única transação (`@Transactional`). A baixa de estoque é um `UPDATE` condicional por produto:

```sql
UPDATE products SET stock = stock - :quantity
WHERE id = :productId AND active = true AND stock >= :quantity
```

No InnoDB esse `UPDATE` trava a linha e sempre lê o valor mais recente, então dois pedidos simultâneos para o mesmo produto são serializados e o segundo enxerga o estoque já baixado. Se alguma linha não for atualizada (retorno `0`), o serviço lança exceção e o rollback desfaz as baixas anteriores do mesmo pedido, nada fica parcial. A conferência de estoque feita antes serve só para dar uma mensagem melhor, quem garante é o `UPDATE`.

Os produtos são atualizados sempre em ordem crescente de id, para dois pedidos com os mesmos itens não travarem um esperando o outro. Se mesmo assim o MySQL acusar deadlock ou timeout de lock, a API responde `409` pedindo para tentar de novo. Não usei lock otimista (`@Version`) porque ele faria pedidos concorrentes falharem mesmo quando há estoque para todos.

O teste `OrderApiTests.concurrentOrdersDoNotOversell` dispara 20 pedidos simultâneos para um produto com estoque 5 e confere que exatamente 5 passam e o estoque termina em 0.

**CEP.** O ViaCEP é chamado só pelo backend (`ViaCepClient`), com timeouts curtos. O `CepService` traduz os resultados: CEP mal formatado `400`, não encontrado `404`, provedor fora do ar ou lento `503`. O frontend mostra o aviso e libera o preenchimento manual. Na criação do pedido, se o endereço vier completo o backend não consulta o CEP; se vier só CEP e número (como no exemplo do enunciado), ele tenta completar e, se não conseguir, responde `400` pedindo o endereço manual. Para simular a indisponibilidade basta subir com `CEP_API_URL=http://localhost:1`.

**Endereço persistido.** O endereço de entrega fica gravado no próprio pedido (colunas em `orders`). Como era pouco código a mais, achei melhor do que descartar a informação.

**Forma de pagamento.** O pedido guarda a forma escolhida (`PIX`, `CREDIT_CARD`, `DEBIT_CARD` ou `CASH`), mas não há cobrança de verdade, é só a informação salva junto do pedido.

**Produtos desativados** somem do catálogo e não podem ser pedidos, mas continuam no banco por causa dos pedidos antigos.

**Imagens dos produtos.** O produto tem um campo opcional `imageUrl`. As fotos dos produtos de exemplo ficam em `frontend/public/products` e vieram do [Unsplash](https://unsplash.com/license), que libera uso gratuito. Produtos sem imagem mostram um placeholder.

**Schema.** Flyway com `ddl-auto=validate`, então o Hibernate só confere se as entidades batem com as migrations.

## Testes

Testes de integração em `backend/src/test` com MockMvc e MySQL real via Testcontainers (precisa do Docker rodando). O ViaCEP é mockado.

```bash
cd backend
./mvnw test
```

Cobrem: pedido válido com total e estoque conferidos, estoque insuficiente sem baixa parcial, quantidade zero, produto inexistente, `401`/`403` nas rotas protegidas, cliente sem acesso a pedido de outro cliente, CEP válido/inexistente/indisponível com pedido manual, e pedidos concorrentes.

## Limitações conhecidas

- HTTP Basic manda a senha em toda requisição; serve para o escopo do desafio, mas em produção precisaria de HTTPS e provavelmente outro esquema de autenticação.
- Não há paginação na listagem de produtos e pedidos.
- O pedido não tem status (pago, enviado, cancelado) nem cancelamento com devolução de estoque, porque o enunciado não pede.
- O `PUT` de produto define o estoque com valor absoluto. Se um admin editar o estoque enquanto pedidos estão sendo feitos, vale o último que gravar.
