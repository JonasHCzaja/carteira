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