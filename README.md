# Carteira de Investimentos
![CI](https://github.com/JonasHCzaja/carteira/actions/workflows/ci.yml/badge.svg)

API REST para registro de operações de compra e venda de ativos e apuração da posição
consolidada, com preço médio ponderado.

> **Status: em construção.** O cadastro de ativos está funcionando. O registro de operações, o
> cálculo de preço médio e os testes automatizados são os próximos passos.

## Por que este projeto

Acompanhar uma carteira de investimentos tem uma regra de negócio que parece simples e não é:
**o preço médio ponderado**. Cada compra o altera, cada venda não, e a ordem das operações dentro
de um mesmo dia muda o resultado. É um domínio pequeno o bastante para caber num projeto pessoal
e exigente o bastante para que a modelagem importe.

## Stack

- Java 25 · Spring Boot 4.2 · Maven
- PostgreSQL 17 em container, gerenciado pelo Docker Compose
- Spring Data JPA / Hibernate · Flyway para migração de schema
- Bean Validation

## Como rodar

**Pré-requisito:** Docker em execução.

```bash
git clone https://github.com/JonasHCzaja/carteira.git
cd carteira
./mvnw spring-boot:run
```

Não é preciso instalar nem configurar o Postgres. O Spring Boot lê o `compose.yaml` da raiz,
sobe o container ao iniciar a aplicação e o derruba ao parar. A primeira execução baixa a imagem.

> Se o Docker não estiver em execução, a aplicação falha ao iniciar com erro de conexão.
> Verifique com `docker ps`.

O schema é criado pelas migrações do Flyway em `src/main/resources/db/migration`. O Hibernate
roda com `ddl-auto=validate`: ele não altera o banco, apenas confere se o schema corresponde às
entidades e **falha na inicialização** se divergir.

A API sobe em `http://localhost:8080`.

### Inspecionar o banco

```bash
docker exec -it carteira-postgres-1 psql -U carteira -d carteira
```

`\dt` lista as tabelas · `\d operacao` descreve uma tabela com constraints e índices · `\q` sai.

As credenciais do `compose.yaml` são deliberadamente simples: esse banco existe apenas na máquina
de quem desenvolve e não guarda dado real. Em produção, credencial em arquivo versionado seria
falha de segurança.

### Recomeçar do zero

```bash
docker compose down -v
```

Apaga o volume e, com ele, os dados e o histórico do Flyway. Na próxima subida as migrações
rodam num banco vazio — que é a única forma de provar que elas funcionam.

## Modelo

```mermaid
classDiagram
    class PessoaJuridica{
      -Long id
      -String nome
      -String cnpj
    }
    class Ativo{
      -Long id
      -String ticker
      -String nome
      -TipoAtivo tipo
      -Moeda moeda
      -PessoaJuridica emissor
    }
    class Operacao{
      -Long id
      -Ativo ativo
      -TipoOperacao tipo
      -BigDecimal quantidade
      -BigDecimal precoUnitario
      -LocalDateTime data
    }
    class Posicao{
      <<calculado>>
      -Ativo ativo
      -BigDecimal quantidade
      -BigDecimal precoMedio
    }
    class TipoAtivo{
        <<enumeration>>
        ACAO
        FII
        ETF
        BDR
    }
    class Moeda{
        <<enumeration>>
        BRL
        USD
    }
    class TipoOperacao{
        <<enumeration>>
        COMPRA
        VENDA
    }
    Ativo "*" --> "1" PessoaJuridica : emitido por
    Operacao "*" --> "1" Ativo : refere-se a
    Posicao ..> Operacao : derivada de

    note for PessoaJuridica "cnpj é nulável: emissor estrangeiro não tem"
    note for Posicao "Não é tabela. Calculada a partir das operações a cada consulta."
```

| Conceito | O que é |
|---|---|
| `PessoaJuridica` | emissor do ativo — a empresa, no caso de ação; o fundo, no caso de FII ou ETF |
| `Ativo` | o papel negociado, identificado pelo ticker |
| `Operacao` | um fato histórico: compra ou venda, com quantidade, preço e instante |
| `Posicao` | **não é tabela** — é calculada a partir das operações a cada consulta |

O **tipo** descreve a classe do ativo e a **moeda** descreve a jurisdição. As duas dimensões são
independentes: `FII` com `BRL` é um fundo imobiliário brasileiro, `FII` com `USD` é um REIT.

## Rotas

| Método | Caminho | Descrição | Respostas |
|---|---|---|---|
| `POST` | `/ativos` | Cadastra um ativo, criando o emissor se necessário | 201 + `Location`, 400, 409 |
| `GET` | `/ativos` | Lista paginada de ativos | 200, 400 |

### Paginação e ordenação

| Parâmetro | Significa | Padrão |
|---|---|---|
| `page` | página, começando em **zero** | `0` |
| `size` | itens por página, no máximo **100** | `20` |
| `sort` | `campo,asc\|desc` — apenas `id`, `ticker`, `nome`, `tipo` ou `moeda` | `ticker,asc` |

Ordenação por campo fora da lista permitida devolve **400** com a relação dos campos aceitos.
O motivo está nas decisões técnicas.

### Exemplo de cadastro

```bash
curl -i -X POST localhost:8080/ativos \
  -H "Content-Type: application/json" \
  -d '{
    "ticker": "PETR4",
    "nome": "Petrobras PN",
    "tipo": "ACAO",
    "moeda": "BRL",
    "emissorNome": "PETROLEO BRASILEIRO S.A. PETROBRAS",
    "emissorCnpj": "33000167000101"
  }'
```

```
HTTP/1.1 201
Location: http://localhost:8080/ativos/1

{"id":1,"ticker":"PETR4","nome":"Petrobras PN","tipo":"ACAO","moeda":"BRL",
 "emissorNome":"PETROLEO BRASILEIRO S.A. PETROBRAS","emissorCnpj":"33000167000101"}
```

Cadastrar um segundo ativo do mesmo emissor **reaproveita** o emissor existente — identificado
pelo CNPJ quando houver, pelo nome quando o emissor for estrangeiro e não tiver um.

### Erros

As respostas de erro seguem a [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457.html), com
`Content-Type: application/problem+json`. O **título** indica a origem do problema antes de você
ler o detalhe.

Validação do corpo, com o campo e o motivo:

```json
{
  "title": "Requisição inválida",
  "status": 400,
  "detail": "Um ou mais campos estão incorretos",
  "campos": { "emissorNome": "O nome do emissor é obrigatório" }
}
```

Valor inexistente num enum, com os valores aceitos:

```json
{
  "title": "Requisição inválida",
  "status": 400,
  "detail": "Valor inválido para 'tipo'. Aceitos: ACAO, FII, ETF, BDR"
}
```

Parâmetro de consulta inválido:

```json
{
  "title": "Parâmetro inválido",
  "status": 400,
  "detail": "Ordenação permitida apenas por: id, ticker, nome, tipo, moeda"
}
```

## Decisões técnicas

As cinco principais estão abaixo. As demais — vinte, no formato completo — estão em
[DECISOES-TECNICAS.md](DECISOES-TECNICAS.md).

**A posição é calculada a cada consulta, a partir das operações.**

Sem isso, apagar uma compra lançada por engano deixaria a posição afirmando que o investidor tem
ações que não tem, e nada avisaria: as duas tabelas estariam consistentes consigo mesmas e
discordando entre si. Escolhi calcular em vez de manter uma tabela porque operação é fato
histórico e posição é conclusão — guardar a conclusão ao lado do fato cria a possibilidade de os
dois discordarem. O custo é processamento a cada leitura; se doer, a saída é cache com
invalidação, não uma segunda fonte de verdade.

**A operação guarda data e hora, não só data.**

Sem a hora, o preço médio passa a depender da ordem de inserção no banco em vez da ordem real dos
negócios. Três operações no mesmo dia — compra de 100 a R$ 10, compra de 100 a R$ 20 e venda de
50 — produzem preço médio **15,00** ou **16,67** conforme a ordem, 11% de diferença na base de
cálculo do imposto. O custo é que o investidor nem sempre sabe a hora exata, e `LocalDateTime` não
carrega fuso — ambíguo no dia em que houver mercados em fusos diferentes.

**O service devolve DTO, nunca entidade.**

A transação é uma fronteira no tempo: dentro dela o banco responde, fora dela não. Mapear no
controller, depois que a transação fechou, faz o proxy da relação `LAZY` lançar
`LazyInitializationException`. Mapear dentro do método transacional resolve de verdade — e
`spring.jpa.open-in-view` está **desligado** justamente para que devolver entidade falhe alto em
vez de funcionar por acidente. O custo é o service conhecer os tipos de resposta.

**A listagem usa `@EntityGraph` para evitar N+1.**

Sem ele, cada ativo da página dispara uma consulta própria para carregar o emissor. Medido com
quatro ativos e dois emissores: **três consultas viram uma**. E como `optional = false` declara
que todo ativo tem emissor, o Hibernate pôde gerar junção **interna** em vez de externa. O custo é
que cada consulta nova precisa declarar o que vai usar — esquecer traz o N+1 de volta, sem erro.

**A ordenação é restrita por lista de permissão, declarada no endpoint.**

O resolvedor de `Sort` do Spring Data repassa qualquer nome de propriedade, incluindo caminhos
aninhados como `emissor.cnpj`; a documentação avisa que a verificação é responsabilidade da
aplicação. Escolhi lista de **permissão** em vez de proibição porque permissão falha fechada: um
campo sensível adicionado amanhã não é ordenável até alguém decidir que é. Ela é uma *constraint*
de Bean Validation no parâmetro do controller — `sort` é query string, e o service não conhece
HTTP. O custo é manter a lista.

## Próximos passos

Em ordem de prioridade:

1. **Endpoints de ativo e operação**, com DTOs e tratamento de erro padronizado pela RFC 9457
2. **Preço médio ponderado**, com os casos de venda e de posição zerada cobertos por teste
3. **Consulta de posição consolidada**
4. **Testes em quatro níveis**: regra de negócio, repositório com Testcontainers, contrato HTTP e
   ponta a ponta
5. **Cotação via API externa**, para valorizar a carteira a preço de mercado
6. **Proventos** — dividendos, JCP e rendimentos de FII, que têm classificação tributária própria
7. **Apuração de imposto de renda**, que depende dos proventos e dos dados cadastrais do emissor
8. **Renda fixa**, que exige outro modelo: não tem ticker nem preço unitário, e preço médio
   ponderado não se aplica a aplicações com taxas e vencimentos distintos

Os itens 5 a 8 estão fora do escopo da primeira versão por decisão, não por esquecimento.
