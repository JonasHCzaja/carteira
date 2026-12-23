# Decisões técnicas — Projeto Carteira

Cada decisão em quatro partes: **a decisão como afirmação** · *sem isso, o que quebra* ·
*escolhi X em vez de Y porque* · *o custo que aceitei*.

---

## Modelagem

**A posição é calculada a cada consulta, a partir das operações.**

Sem isso, apagar uma compra lançada por engano deixaria a posição afirmando que o investidor tem
ações que não tem, e nada avisaria: as duas tabelas estariam consistentes consigo mesmas e
discordando entre si. Escolhi calcular em vez de manter uma tabela de posição porque operação é
fato histórico e posição é conclusão — guardar a conclusão ao lado do fato cria a possibilidade
de os dois discordarem.

O custo é processamento a cada leitura, crescendo com o número de operações. Se isso virar
problema, a saída é cache com invalidação por operação, e não uma segunda fonte de verdade.

**A mesma entidade `PessoaJuridica` exerce papéis diferentes, e o papel fica no nome do campo.**

Sem essa separação, eu precisaria de uma entidade `Emissor` e outra `Administradora` com os
mesmos dois campos — nome e CNPJ — e teria que escolher uma delas para a corretora depois.
Escolhi um tipo só, referenciado por `Ativo.emissor` e, quando o IR entrar, por
`Ativo.administradora`, porque empresa, fundo e administradora são estruturalmente idênticos: o
que muda é a relação, não a coisa.

O custo é que o nome do tipo não diz o papel, e quem lê `PessoaJuridica` isolada não sabe para
que ela serve. É o nome do campo que carrega essa informação.

**O tipo do ativo descreve a classe; a moeda descreve a jurisdição.**

Sem essa separação, cada classe nova multiplicaria pelos mercados — `ACAO_BR`, `ACAO_US`,
`FII_BR`, `REIT_US` — e o enum cresceria por multiplicação em vez de soma. Escolhi duas dimensões
independentes em vez de valores compostos porque *stock* e ação são a mesma classe de ativo em
jurisdições diferentes, e o que de fato varia entre elas é o tratamento tributário, que é função
das duas dimensões juntas.

O custo é que o nome do tipo não é o nome que o investidor usa: um ativo com tipo `FII` e moeda
`USD` é um REIT, e a tradução fica na camada de apresentação.

**Renda fixa está fora do modelo da primeira versão.**

Sem essa exclusão, o enum aceitaria um CDB e o sistema calcularia preço médio ponderado sobre
aplicações com taxas e vencimentos diferentes — um número aritmeticamente válido e semanticamente
vazio. Escolhi remover o valor do enum em vez de aceitar e ignorar, porque tipo que permite estado
inválido empurra a verificação para o tempo de execução.

O custo é que a carteira não representa a parte de renda fixa do investidor. O ganho é que tudo
que ela representa, ela representa corretamente.

**Quantidade e preço são `BigDecimal` com escala 8.**

Sem isso, `double` introduziria erro de representação binária em valores decimais — `0,1` não
tem representação exata — e o erro acumularia a cada operação. Escolhi escala 8 em vez de 2
porque **preço médio é resultado de divisão**: truncar em duas casas a cada cálculo acumula
diferença ao longo de dezenas de operações. Quantidade também é decimal porque fração de ação
existe no mercado americano.

O custo é guardar precisão que o mercado não cota. O arredondamento acontece só na apresentação.

**A operação guarda data e hora, não só data.**

Sem a hora, o preço médio passaria a depender da ordem de inserção no banco em vez da ordem real
dos negócios. Três operações no mesmo dia — compra de 100 a R$ 10, compra de 100 a R$ 20 e venda
de 50 — produzem preço médio **15,00** ou **16,67** conforme a ordem, uma diferença de 11% na base
de cálculo do imposto. Escolhi `LocalDateTime` em vez de `LocalDate` com desempate pelo id, porque
o id só reflete a cronologia enquanto o lançamento for cronológico, e o primeiro uso real de um
sistema de carteira é cadastrar histórico de trás para frente.

O custo é duplo: o investidor nem sempre sabe a hora exata da execução, e `LocalDateTime` não
carrega fuso — uma operação às 16h na bolsa americana fica ambígua no dia em que houver mercados
em fusos diferentes. `Instant` resolveria o segundo, complicando tudo hoje.

**Enums são gravados por nome, com `@Enumerated(EnumType.STRING)`.**

Sem a anotação, o padrão do JPA é `ORDINAL`: ele grava a *posição* do valor no enum. No dia em que
alguém acrescentar um valor no meio da lista, todas as linhas já gravadas passam a significar
outra coisa — e nada quebra, nada avisa, os dados só ficam errados. Escolhi `STRING` em vez do
padrão porque a coluna passa a ser legível em `psql` e imune a reordenação.

O custo são alguns bytes por linha.

**Emissor estrangeiro é identificado por nome; brasileiro, por CNPJ.**

Sem essa ramificação, `findByCnpj(null)` vira `where cnpj = null` no SQL, que nunca é verdadeiro —
a busca nunca acha, e **cada ativo em dólar criaria um emissor duplicado**. A restrição `unique`
não impede, porque no Postgres dois nulos não conflitam. Escolhi cair para busca por nome quando
não há CNPJ, em vez de exigir um identificador artificial, porque empresa americana não tem CNPJ
e inventar um seria gravar mentira.

O custo é que dois emissores estrangeiros com nome idêntico seriam tratados como um só.

**Os dados do emissor são preenchidos manualmente.**

Sem isso, eu dependeria da BrasilAPI para registrar um ativo. Ela resolve ações a partir do
prefixo do ticker, mas **não devolve CNPJ de fundos** — e a CVM, que publica o CNPJ dos fundos,
não publica o ticker. A integração cobriria metade da carteira. Escolhi digitação manual em vez
de integração porque o CNPJ só é consumido pelo relatório de IR, que ainda não existe, e porque
uma carteira pessoal tem vinte ativos digitados uma vez na vida.

O custo é digitação, e uma armadilha registrada: a B3 devolve o CNPJ **sem os zeros à esquerda** —
`"191"` para `00.000.000/0001-91`. Quando o enriquecimento entrar, ele precisa ser opcional e
nunca bloquear o cadastro.

---

## Banco de dados

**As chaves estrangeiras usam `ON DELETE RESTRICT`.**

Sem isso — com `CASCADE`, que é o que um exemplo copiado traz — apagar um emissor apagaria todos
os seus ativos, e o cascade seguinte apagaria **todas as operações deles**. Num sistema cujo
propósito é guardar fatos para apurar imposto, um `delete` numa linha destruiria o histórico
inteiro, em silêncio. Escolhi recusar a exclusão em vez de propagá-la porque operação é registro
histórico, não dado descartável.

O custo é que apagar um emissor exige apagar os filhos antes, conscientemente.

**As colunas de chave estrangeira têm índice explícito.**

Sem eles, a consulta central do sistema — *todas as operações deste ativo* — varre a tabela
inteira a cada cálculo de posição. O Postgres cria índice para `primary key` e `unique`, mas
**não para chave estrangeira**, e muita gente supõe que sim. Escolhi indexar `operacao.ativo_id`
e `ativo.emissor_id` em vez de confiar no padrão.

O custo é escrita um pouco mais lenta e espaço em disco, proporcional à tabela.

**O banco não tem `CHECK` espelhando os enums.**

Sem eles, um `UPDATE` manual via `psql` poderia gravar um valor que o enum não conhece. Escolhi
não acrescentá-los porque a aplicação é a única escritora, e porque o Jackson já recusa valor
inválido na desserialização, antes de o service existir — o valor nunca chega ao banco por nenhum
caminho da aplicação. Acrescentá-los faria cada valor novo no enum exigir uma migração, e o
`ddl-auto=validate` **não confere `CHECK`**, então enum e banco poderiam divergir sem ninguém
perceber.

O custo é não haver defesa contra escrita manual ou contra um segundo sistema no mesmo banco.

**O CNPJ é gravado com 14 caracteres, sem pontuação.**

Sem normalização, `00.000.000/0001-91` e `00000000000191` conviveriam como strings diferentes, e a
restrição `uk_pessoa_juridica_cnpj` **não impediria a duplicata que ela existe para impedir**.
Escolhi exigir o formato na entrada, com `@Pattern`, em vez de normalizar no service, porque o
contrato fica explícito e o erro chega ao cliente como 400 em vez de virar dado sujo.

O custo é rigidez: o cliente precisa limpar a pontuação antes de enviar.

---

## JPA e consultas

**As relações são `LAZY` e `optional = false`, e a listagem usa `@EntityGraph`.**

Sem o `@EntityGraph`, cada ativo da página dispara uma consulta própria para carregar o emissor —
o problema N+1. Medido com quatro ativos e dois emissores: **três consultas** viram **uma**.
Escolhi `LAZY` com `@EntityGraph` na consulta específica em vez de `EAGER` na entidade porque
`EAGER` traria o emissor em *toda* leitura, inclusive onde ele não é usado.

Efeito colateral que não foi planejado e vale registrar: como `optional = false` declara que todo
ativo tem emissor, o Hibernate pôde gerar **junção interna** em vez de externa.

O custo é que a consulta precisa declarar o que vai usar — esquecer o `@EntityGraph` numa consulta
nova traz o N+1 de volta, sem erro.

**O service devolve DTO, nunca entidade.**

Sem isso, o mapeamento aconteceria no controller, depois que a transação fechou — e o proxy da
relação `LAZY` não consegue mais ir ao banco: `LazyInitializationException`. Escolhi mapear dentro
do método transacional em vez de manter o padrão do projeto anterior, onde o service devolvia a
entidade, porque **a transação é uma fronteira no tempo** e tudo que depende do banco precisa
acontecer enquanto o banco está ouvindo.

O custo é o service conhecer os tipos de resposta da camada web.

**`spring.jpa.open-in-view` está desligado.**

Sem desligar, o Spring mantém a sessão do Hibernate aberta até a resposta ser escrita — o que faz
o código acima funcionar por acidente, produz consultas ao banco durante a serialização, e esconde
o erro de arquitetura em vez de denunciá-lo. Escolhi desligar em vez de aceitar o padrão porque,
com ele desligado, devolver entidade do service **falha alto** em vez de funcionar em silêncio.

O custo é que qualquer acesso a relação `LAZY` fora da transação quebra — que é exatamente o
comportamento desejado.

---

## Contrato da API

**Nenhuma entidade aparece em DTO de requisição ou de resposta.**

Sem isso, um campo novo em `Ativo` passaria a aparecer no JSON de operação sem ninguém decidir, e
a requisição exigiria que o cliente enviasse um objeto `Ativo` completo — que o Jackson montaria
desanexado, levando o Hibernate a tentar persistir uma entidade que ele não gerencia. Escolhi
receber a **referência** — o ticker, o CNPJ — e resolver no service.

O custo é um objeto a mais por operação de leitura e escrita.

**A ordenação é restrita por lista de permissão, declarada no endpoint.**

Sem ela, o resolvedor de `Sort` do Spring Data repassa qualquer nome de propriedade, incluindo
caminhos aninhados como `emissor.cnpj` — a própria documentação avisa que a verificação é
responsabilidade da aplicação. Escolhi lista de **permissão** em vez de proibição porque permissão
falha fechada: um campo sensível adicionado amanhã não é ordenável até alguém decidir que é. E
escolhi declará-la como *constraint* de Bean Validation no parâmetro do controller, em vez de
verificar dentro do service, porque `sort` é parâmetro de query string e o service não deve
conhecer HTTP.

O custo é manter a lista a cada campo novo que deva ser ordenável.

**A resposta da listagem é `PagedModel`, não `Page`.**

Sem isso, o JSON exporia `PageImpl`, que é tipo interno do Spring Data — a própria equipe
desaconselha, porque mudanças nele alteram a resposta de forma incompatível. É o argumento do DTO
aplicado a uma classe de framework.

O custo é uma etapa de embrulho no controller e um nível a mais no JSON.

**A mensagem de erro lista os valores aceitos de um enum, mas não ecoa o campo de ordenação
recusado.**

Parece contraditório e não é. Valor de enum **faz parte do contrato público** — está na
documentação da API, e dizer quais são ajuda o cliente a se corrigir. Já o nome de um campo
recusado na ordenação revela a existência de colunas que o DTO esconde, e permite enumerá-las por
tentativa. O princípio não é "nunca revele"; é **"não revele o que o contrato esconde"**.

O custo é precisar julgar caso a caso, em vez de aplicar uma regra única.

**Um endpoint de listagem com filtros opcionais, não uma rota por combinação.**

Sem isso, cada filtro novo multiplicaria as rotas: com `ticker`, `tipo` e `moeda`, o desenho por
`params` exige **sete** métodos — um para cada subconjunto não vazio — e com quatro filtros,
quinze. Escolhi um endpoint com parâmetros opcionais em vez de rotas separadas porque filtro é
parâmetro e não rota, e porque **a forma do endpoint é contrato público enquanto a implementação
do service não é**: decidir agora custa zero e evita quebrar clientes depois.

O custo é um desvio no controller escolhendo qual consulta chamar — lógica numa camada que
deveria só traduzir HTTP. Quando o segundo filtro entrar, ele vira um objeto de filtro passado ao
service, com `Specification` montando a consulta, e o controller volta a ser tradução pura.

**Filtro sem resultado devolve 200 com coleção vazia; 404 é só para recurso nomeado na URL.**

Sem essa distinção, `GET /operacoes?ticker=XXXX` devolveria erro para uma pergunta que foi
respondida — "quais operações têm este ticker?" tem "nenhuma" como resposta válida. O 404 é para
`GET /ativos/{id}`, onde a URL nomeia **um recurso específico** que não existe; a coleção
`/operacoes` existe sempre.

Há também uma razão técnica para não implementar isso com `Page.isEmpty()`: ele significa "esta
página não tem elementos", não "a consulta não encontrou nada" — pedir a página 99 de um
resultado de duas páginas devolveria vazio e geraria um erro falso. Quem responde "nada
encontrado" é `getTotalElements() == 0`.

O custo é que o cliente precisa distinguir "lista vazia" de "lista não pedida" por conta própria.

**Parâmetro de filtro presente e vazio é recusado com 400, não interpretado.**

Sem isso, `?ticker=` cairia na busca filtrada por string vazia, não casaria com nada, e devolveria
uma lista vazia — comportamento que ninguém escolheu, apenas sobrou. Escolhi recusar, com
`@Size(min = 1)`, em vez de tratar como ausência de filtro, pelo mesmo princípio que faz o ticker
desconhecido devolver 404 em vez de criar o ativo: **pedido ambíguo é recusado, não adivinhado.**

O custo é que um formulário HTML com campo em branco envia `?ticker=` e recebe 400 — cabe ao
cliente omitir o parâmetro quando não quiser filtrar.

**O ativo não é criado a partir de uma operação de compra.**

Sem o 404, um ticker digitado errado criaria um ativo novo em silêncio, e a carteira passaria a
exibir uma posição fantasma — num sistema cujo propósito inteiro é estar certo. A criação
automática do **emissor** é diferente porque a requisição carrega nome e CNPJ; a operação carrega
só o ticker, que não basta para criar um ativo correto: faltariam nome, tipo, moeda e emissor.

**Criação automática só é segura quando o pedido traz o suficiente para criar a coisa certa.**

O custo são dois passos para a primeira compra de cada papel. Isso muda quando o ticker puder ser
verificado contra uma fonte externa — a lista de tickers da B3 —, e aí a criação automática passa
a ser defensável, porque a fonte recusa o ticker inexistente e fornece nome e tipo.

**Os títulos dos erros distinguem a origem: "Requisição inválida" para o corpo, "Parâmetro
inválido" para a query string.**

Sem essa distinção, o cliente recebe o mesmo 400 para dois problemas em lugares diferentes e
precisa ler o detalhe para saber onde procurar. O título diz isso antes.

O custo é um título a mais para manter coerente.

---

## Estrutura e ferramentas

**O código é organizado por funcionalidade, não por camada.**

Sem isso, o repositório precisa ser `public` para o service de outro pacote enxergá-lo — e aí o
controller também consegue chamá-lo, pulando o service e toda a validação. O que impediria isso
seria apenas disciplina. Com um pacote por conceito, o repositório pode ser *package-private* e o
atalho deixa de compilar. Escolhi isso em vez da organização por camada do projeto anterior porque
o compilador passa a sustentar a arquitetura.

O custo é que "mostre todos os controllers" fica mais difícil — pergunta que quase nunca se faz,
diferente de "onde está o código de operações".

**O wrapper do Maven está fixado na linha 3.9.**

Sem isso, o projeto usa o 3.10 que o Initializr gera, e a integração Maven do IntelliJ falha ao
construir o modelo do projeto: o build funciona no terminal e a IDE fica sem classpath, com um
erro que não menciona versão nenhuma. Escolhi fixar a versão no wrapper em vez de atualizar a IDE
no meio do trabalho, porque o wrapper é do projeto e vale para qualquer máquina que o abrir.

O custo é ficar uma versão atrás do Maven atual, até a IDE acompanhar.

**O projeto usa Spring Boot 4.2, lançada seis dias antes do início.**

Sem essa escolha, eu começaria um projeto novo já uma menor atrás, e `RestTemplate` — depreciado
na 4.2 — continuaria parecendo a opção padrão. Escolhi a `4.2.0` em vez da `4.1.3` porque nenhuma
das mudanças da versão toca a stack deste projeto, e porque as depreciações apontam para o que eu
já uso.

O custo é não ter as correções acumuladas de três releases de patch, e depender quase só da
documentação oficial — com poucos dias de lançada, a versão não tem conteúdo de terceiros. O mesmo
vale para o Jackson 3, que veio junto e mudou o pacote raiz de `com.fasterxml` para
`tools.jackson`: todo exemplo que existe na internet é da versão anterior.
