# Desafio Técnico — Catálogo e Pedidos

## Objetivo

Construir uma aplicação web para consultar produtos, criar pedidos e acompanhar o estoque. O desafio avalia uma API REST com Java e Spring Boot, uma interface Vue, persistência em MySQL, autorização por perfis com Spring Security e integração com um serviço externo de CEP.

## Prompt para Cursor — implementar o desafio_gpdf

Leia o `README.md` e implemente o desafio descrito nele neste repositório. Antes de alterar arquivos, inspecione a estrutura existente e apresente um plano curto. Se estiver vazio, crie backend e frontend conforme a estrutura esperada abaixo. Trabalhe em etapas pequenas e atualize o README com os comandos reais.

## Estrutura esperada do repositório

```text
desafio_gpdf/
├── backend/
├── frontend/
└── README.md
```

- O backend Spring Boot deve ficar em `backend/`.
- A aplicação Vue deve ficar em `frontend/`.
- Mantenha o `README.md` na raiz com as instruções para configurar e executar os dois.
- Se essa organização não fizer sentido diante da estrutura existente, explique o motivo e sugira uma alternativa.

## Stack obrigatória

- Java 17 ou superior e Spring Boot.
- MySQL para persistir produtos, pedidos e itens. Não substitua MySQL por H2.
- Vue 3 com TypeScript e Vite.
- Spring Security com roles `ADMIN` e `CLIENT`.
- BCrypt nas senhas fictícias de demonstração.
- Consulta de CEP feita pelo backend, nunca diretamente pelo navegador.

## Regras de negócio

- Backend é a fonte de verdade para preços e totais.
- Pedido contém um ou mais itens; quantidades devem ser positivas e os produtos devem existir.
- Valide o pedido inteiro antes de concluir. Pedido e baixa de estoque devem ser atômicos; falha em qualquer item não pode deixar baixa parcial.
- Trate concorrência para que pedidos simultâneos não consumam mais unidades do que o estoque. Use uma abordagem transacional simples apropriada ao MySQL e explique-a.
- `CLIENT` cria pedidos e consulta somente os próprios. `ADMIN` gerencia produtos e consulta todos os pedidos.
- Catálogo pode ser público; proteja operações de escrita.
- Se a integração de CEP falhar ou não encontrar o CEP, permita endereço manual e mantenha o pedido disponível.

## Implementação

1. Configure schema ou migrations reproduzíveis para MySQL, variáveis de ambiente e dados fictícios. Não grave credenciais reais.
2. Use DTOs de entrada e saída, validações e respostas de erro consistentes; não exponha entidades JPA diretamente.
3. Configure usuários fictícios de demonstração para desenvolvimento, com roles diferentes e senhas BCrypt. Não implemente cadastro, recuperação de senha ou JWT; ficam fora do escopo.
4. Use HTTP Basic para manter a autenticação simples e documente o comportamento. Configure CORS para o frontend local e faça a interface conseguir enviar as credenciais de demonstração.
5. Crie no Vue catálogo, carrinho/itens do pedido, endereço com busca de CEP e confirmação. Inclua carregamento, vazio, sucesso e erro.
6. Isole a integração externa em serviço backend; falha do provedor não deve derrubar a API.
7. Documente configuração MySQL, variáveis, credenciais fictícias e como iniciar backend/frontend.

## Restrições e conclusão

- Não invente requisitos novos nem inclua serviços pagos.
- Prefira código pequeno e legível a arquitetura elaborada.
- Ao terminar, informe o que implementou, os comandos executados e qualquer limitação restante.

## Requisitos obrigatórios

- Java 17 ou superior.
- Spring Boot para a API REST.
- MySQL obrigatório para persistir produtos, pedidos e itens.
- Vue 3 para a interface web.
- Spring Security com os perfis `ADMIN` e `CLIENT`.
- Consulta de CEP feita pelo backend a um serviço externo.

Não é necessário criar cadastro nem recuperação de senha. Para manter o escopo controlado, use usuários fictícios de demonstração configurados para desenvolvimento, com senhas codificadas com BCrypt. Não use credenciais reais.

## Funcionalidades

### Catálogo de produtos

- Listar produtos com nome, descrição, preço e estoque disponível.
- Somente `ADMIN` pode criar, editar ou desativar produtos.
- A consulta do catálogo pode ser pública.

### Pedidos

- `CLIENT` autenticado pode criar pedidos com um ou mais produtos e quantidades.
- Validar produtos existentes, quantidades maiores que zero e estoque suficiente.
- O backend busca os preços e calcula o total; valores enviados pelo frontend não são confiáveis.
- Se qualquer item for inválido ou não houver estoque, o pedido inteiro deve falhar sem alterar parcialmente o estoque.
- Registrar pedido e itens e atualizar o estoque de forma transacional.
- `CLIENT` consulta os próprios pedidos; `ADMIN` pode consultar todos.
- Retornar status HTTP apropriados e mensagens de erro compreensíveis.

### Consulta de CEP

- No formulário de endereço, permitir informar o CEP.
- O Vue chama o backend, que consulta um serviço de CEP e devolve os dados encontrados.
- Se o CEP for inválido ou o serviço estiver indisponível, informar o problema e permitir preencher o endereço manualmente.
- Não é necessário persistir o endereço se isso aumentar demais o escopo; explique a decisão.

## Passo a passo sugerido

1. **Planeje o domínio.** Defina produto, pedido e item do pedido. Desenhe os relacionamentos e descreva as regras de estoque.
2. **Configure o ambiente.** Crie a aplicação Spring Boot, o projeto Vue e a conexão MySQL. Inclua dados de demonstração.
3. **Implemente o catálogo.** Crie a API de consulta e as operações administrativas de produto.
4. **Implemente pedidos.** Valide toda a solicitação, calcule os valores no backend e persista pedido e baixa de estoque em uma transação.
5. **Adicione Spring Security.** Configure os perfis `ADMIN` e `CLIENT` e proteja as operações conforme as regras abaixo. Demonstre respostas `401` e `403`.
6. **Construa a interface Vue.** Liste produtos, permita montar e enviar um pedido e exiba estados de carregamento, sucesso e erro. Inclua login simples para os usuários de demonstração.
7. **Conecte a consulta de CEP.** Faça a chamada externa pelo backend e mantenha o preenchimento manual como alternativa.
8. **Teste e documente.** Cubra as regras principais e explique como configurar e executar o sistema do zero.

## API sugerida

Os caminhos e formatos podem ser diferentes; documente o contrato escolhido.

- `GET /api/products` — consultar catálogo.
- `POST /api/products` — criar produto (`ADMIN`).
- `PUT /api/products/{id}` — atualizar produto (`ADMIN`).
- `POST /api/orders` — criar pedido (`CLIENT`).
- `GET /api/orders` — pedidos próprios (`CLIENT`) ou todos (`ADMIN`).
- `GET /api/addresses/cep/{cep}` — consultar CEP pelo backend.

Exemplo de requisição para criar pedido:

```json
{
  "items": [
    { "productId": 1, "quantity": 2 },
    { "productId": 3, "quantity": 1 }
  ],
  "address": {
    "cep": "01001000",
    "number": "100",
    "complement": "Apto 12"
  }
}
```

Não envie preço ou total como fonte de verdade. Se esses campos forem recebidos, o backend deve ignorá-los ou rejeitá-los.

## Cenários mínimos de verificação

- Criar pedido válido e conferir pedido, total e estoque atualizado.
- Pedir mais unidades que o estoque e conferir que nada foi baixado parcialmente.
- Enviar quantidade zero ou produto inexistente.
- Verificar que `CLIENT` não cadastra produtos e que `ADMIN` consegue.
- Verificar que um cliente não consulta pedidos de outro cliente.
- Testar CEP válido, inexistente e indisponibilidade da integração; o pedido deve continuar possível com endereço manual.
- Verificar que requisições concorrentes não vendem além do estoque. Explique a estratégia adotada.

## Como entregar (fork + Pull Request)

Você **não precisa de permissão** para enviar commits diretamente a este repositório. O fluxo é:

1. Faça um **fork** deste repositório para a sua conta no GitHub.
2. Clone **o seu fork** (não o repositório original):

```bash
git clone https://github.com/<seu-usuario>/desafio_gpdf.git
cd desafio_gpdf
```

3. Crie uma branch para a implementação:

```bash
git checkout -b feat/desafio-catalogo-pedidos
```

4. Implemente o desafio, faça commits e envie as alterações para o **seu fork**:

```bash
git add .
git commit -m "feat: implementação do desafio catálogo e pedidos"
git push -u origin feat/desafio-catalogo-pedidos
```

5. No GitHub, abra um **Pull Request** do seu fork (branch da implementação) para o repositório original (`rostandsantos/desafio_gpdf`, branch `main`), para revisão.

## Entrega

No Pull Request e no `README.md` da raiz, inclua instruções para:

- versões e pré-requisitos;
- configurar MySQL e variáveis de ambiente;
- iniciar backend e frontend;
- usar credenciais fictícias de demonstração;
- consultar endpoints;
- entender decisões técnicas e limitações conhecidas.

## Critérios de avaliação

- Regras de negócio corretas e ausência de baixa parcial de estoque.
- Uso adequado de transação e persistência MySQL.
- API Spring Boot organizada e clara.
- Autenticação e autorização coerentes com os perfis.
- Interface Vue integrada à API e tratamento de estados e erros.
- Consulta de CEP encapsulada no backend e com fallback manual.
- Instruções reproduzíveis e capacidade de explicar as escolhas.
