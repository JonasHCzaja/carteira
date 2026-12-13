# Carteira de Investimentos
![CI](https://github.com/JonasHCzaja/carteira/actions/workflows/ci.yml/badge.svg)

API REST para registro de operações de compra e venda de ativos e apuração da posição
consolidada, com preço médio ponderado.

> **Status: em construção.** O modelo de domínio e o schema estão prontos. Os endpoints, as
> regras de negócio e os testes são os próximos passos.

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
