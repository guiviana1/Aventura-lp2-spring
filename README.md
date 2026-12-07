# Aventura Solo — a maldição de Pedravale

Jogo de aventura em Java (LP2) evoluído a partir da versão "Aventura Spring" da Unidade 1.
O mesmo jogo pode ser jogado de **duas formas ao mesmo tempo**, no mesmo processo Spring Boot:

- **No terminal (CLI)**: menus numerados, do início da aventura até a tela de vitória ou derrota.
- **Pela API REST**: as mesmas ações (atacar, curar, avançar, consultar personagens...) via HTTP.

Os dois usam os mesmos services e a mesma memória: uma partida criada no terminal aparece em `GET /jogo`,
e uma partida criada com `POST /jogo` pode ser continuada no terminal ("Continuar aventura").

Tecnologias: Java 21, Spring Boot 4.1.1 (`spring-boot-starter-webmvc`), Maven (wrapper `mvnw`), JUnit 5 + AssertJ + MockMvc.
Sem banco de dados: tudo fica em memória enquanto a aplicação estiver rodando.

> **Guia rápido:** [`docs/GUIA.md`](docs/GUIA.md) reúne em poucas páginas como rodar, jogar, testar, fazer as
> requisições e qual método do código atende cada rota.

---

---

## 1. A história

Uma maldição se espalha pelas terras de **Pedravale**: as plantações secam, os mortos não descansam e as feras
enlouquecem. O herói (um **Guerreiro** ou um **Mago**) deixa a vila para encontrar a origem do mal e destruí-la.

A jornada começa na **Floresta Sombria**. Ao limpar cada cenário, o jogador escolhe um de dois caminhos, e cada escolha
leva a um lugar diferente. São 7 cenários e **4 finais diferentes**: cada um tem um chefe, uma relíquia e um texto
de desfecho próprios.

| Cenário | Inimigos (vida/dano) | Tipo | Missão (recompensa) |
|---|---|---|---|
| Floresta Sombria (início) | Goblin Batedor 25/5, Goblin da Floresta 30/6 | `Goblin` | Problemas na Floresta (20 ouro + Poção de Cura) |
| Pântano Nebuloso | Lobo do Pântano 40/7 | `Lobo` | Uivos na Névoa (30 ouro + Espada de Ferro +6 + Poção) |
| Caverna de Cristal | Troll da Caverna 55/9 | `Troll` | O Gigante de Cristal (30 ouro + Machado de Guerra +8 + Poção) |
| Cripta Esquecida (final) | Esqueleto Guardião 40/9, Rei Esqueleto 75/12 | `Esqueleto` | Ossos Inquietos (150 ouro + Coroa do Rei Esqueleto) |
| Torre do Feiticeiro (final) | Lobo Espectral 45/8, Lich da Torre 70/13 | `Lobo`, `Esqueleto` | A Queda do Lich (160 ouro + Grimório Proibido) |
| Covil do Dragão (final) | Dragão Ancião 110/14 | `Dragao` | Matador de Dragões (200 ouro + Escama do Dragão Ancião) |
| Mina Abandonada (final) | Goblin Minerador 30/6, Troll Rei 85/11 | `Goblin`, `Troll` | O Coração da Montanha (170 ouro + Fragmento da Pedra Negra) |

**Classes de herói**

| Classe | Vida | Ataque normal | Habilidade especial | Kit inicial |
|---|---|---|---|---|
| Guerreiro | 120 | 12 + bônus da arma | **Golpe Furioso**: sacrifica 15 de vida e causa (12 + bônus) × 2 + 5 | Espada Curta (+3) equipada, 2 Poções de Cura |
| Mago | 85 (mana 50) | Rajada Arcana: 9 + metade do bônus; recupera 5 de mana | **Bola de Fogo**: custa 20 de mana e causa 35 + bônus | Cajado de Aprendiz (+2) equipado, 2 Poções de Cura |

**Inimigos** (cada um ataca de um jeito, por polimorfismo):

- `Goblin`: 30% de chance de atacar duas vezes.
- `Esqueleto`: a cada 3 ataques, um golpe pesado com dano dobrado.
- `Lobo`: fúria, o dano aumenta 2 a cada ataque.
- `Troll`: regenera 5 de vida antes de atacar (se estiver ferido).
- `Dragao`: a cada 2 ataques, Sopro de Fogo (+10 de dano).

**Regras principais**

- Cada ação do herói é um turno. Se o inimigo sobrevive, ele **revida**. Beber poção ou usar item com inimigo
  presente também custa o turno (o inimigo revida). Equipar arma não custa turno.
- Derrotar o chefe de um cenário conclui a missão dele e entrega a recompensa (ouro + itens).
- Só é possível **avançar** com o cenário limpo e com pelo menos **20 de vida**.
- **Descansar** recupera 30 de vida (e 20 de mana do Mago), só com o cenário limpo e uma vez por cenário.
- Derrotar o chefe de um cenário final = **VITÓRIA**. Vida 0 = **DERROTA**. Depois disso a partida não aceita mais ações.

---

## 2. Como executar

Pré-requisito: **JDK 21** instalado (`java -version`). Não é preciso instalar o Maven, o projeto usa o wrapper `mvnw`.

### Opção A: direto pelo Maven

```bash
./mvnw spring-boot:run          # Linux / macOS
mvnw.cmd spring-boot:run        # Windows (cmd ou PowerShell)
```

Use `./mvnw -q spring-boot:run` para esconder o log do Maven antes da tela do jogo.

### Opção B: gerar o jar e executar (recomendado para jogar no terminal)

```bash
./mvnw package                                       # compila, roda os testes e gera o jar
java -jar target/aventura-spring-0.0.1-SNAPSHOT.jar
```

No Windows:

```bat
mvnw.cmd package
java -jar target\aventura-spring-0.0.1-SNAPSHOT.jar
```

Para gerar o jar sem rodar os testes: `./mvnw -DskipTests package`.

Ao subir, a aplicação mostra o menu do jogo no terminal **e** atende a API REST em `http://localhost:8080`.
No modo só API (veja abaixo) o terminal mostra apenas a linha `API REST rodando em http://localhost:8080 ...`.

**Windows (acentos e símbolos):** o jogo lê o teclado na codificação do console, então nomes como "João" funcionam.
Para ver também os símbolos `⚠`, `→` e `—` (em vez de `?`), rode `chcp 65001` no terminal antes do `java -jar`.


**Como encerrar**

- No menu principal, opção **0) Sair**: encerra o jogo **e** o servidor.
- Se a entrada do terminal acabar (Ctrl+D, ou fim de um arquivo redirecionado), só o terminal para.
  A API continua no ar; use **Ctrl+C** para parar o servidor.
- No modo só API, use Ctrl+C.

---

## 3. Como jogar no terminal

Tudo é feito digitando o **número** da opção e Enter.

### Menu principal

```
================================================================
  AVENTURA SOLO — a maldição de Pedravale
================================================================
  1) Nova aventura
  2) Continuar aventura
  3) Consultar personagens
  4) Ver mapa da aventura
  5) Sobre / API REST
  0) Sair
```

| Opção | O que faz |
|---|---|
| 1) Nova aventura | Pede o nome (Enter = Kael) e a classe (1 = Guerreiro, 2 = Mago) e começa a partida. |
| 2) Continuar aventura | Lista as partidas em andamento, **inclusive as criadas pela API**, e retoma a escolhida pelo número. |
| 3) Consultar personagens | Listar todos, filtrar por classe, somente vivos, ranking (mais ouro primeiro) e detalhes por id. |
| 4) Ver mapa da aventura | Desenha a árvore de decisão com os inimigos, a altura, o número de cenários e os finais. |
| 5) Sobre / API REST | Mostra o endereço real da API e as principais rotas. |
| 0) Sair | Encerra o jogo e o servidor. |

### Dicas

- **Equipe as armas das recompensas**: a Espada de Ferro (+6, Pântano) e o Machado de Guerra (+8, Caverna) fazem muita
  diferença no final. Opção 5 ("Equipar arma") e depois a posição da arma no inventário.
- **Descanse** sempre que limpar um cenário: é cura de graça, uma vez por cenário.
- **Guerreiro**: o Golpe Furioso é ótimo para terminar lutas rápido, mas custa vida. Ele não funciona com 15 de vida ou menos.
- **Mago**: alterne ataques normais (que recuperam mana) com a Bola de Fogo. O Mago tem pouca vida: beba poções cedo.
- Não beba poção com a vida quase cheia: ela cura só o que falta e é consumida mesmo assim. Com a vida cheia o jogo recusa.
- O **Esqueleto** bate dobrado a cada 3 ataques e o **Dragão** solta fogo a cada 2: conte os turnos.

---

## 4. API REST

Base: `http://localhost:8080`. Corpo e respostas em JSON. As ações devolvem o estado completo da partida
(`PartidaResponse`), com `ultimosEventos` contando o que aconteceu no turno.

### Rotas

| Método | Rota | Parâmetros / corpo | Resposta |
|---|---|---|---|
| POST | `/jogo` | corpo opcional `{"nomeHeroi": "Kael", "classe": "MAGO"}` (`classe`: GUERREIRO ou MAGO, sem diferenciar maiúsculas; padrão Kael / GUERREIRO) | **201** + `Location: /jogo/{id}` + `PartidaResponse` |
| GET | `/jogo` | `?situacao=EM_ANDAMENTO\|VITORIA\|DERROTA` (opcional, sem diferenciar maiúsculas) | lista resumida: `{id, nomeHeroi, classe, vida, vidaMaxima, nomeCenario, situacao}` |
| GET | `/jogo/{id}` | – | `PartidaResponse` |
| GET | `/jogo/{id}/inventario` | `?tipo=arma\|pocao\|reliquia` (opcional; aceita acento, ex.: `poção`; outro tipo → 400) | itens `{posicao, nome, tipo, valor, descricao}`; `posicao` é sempre a posição no inventário completo |
| GET | `/jogo/{id}/missoes` | – | `{titulo, descricao, alvo, estado, ouroRecompensa, recompensas}` |
| GET | `/jogo/{id}/cenario` | – | `{nome, descricao, finalDaAventura, limpo, inimigos}` |
| GET | `/jogo/{id}/mapa` | – | árvore do mapa com `visitado` e `atual` desta partida |
| POST | `/jogo/{id}/atacar` | – | ataque normal; o inimigo revida se sobreviver |
| POST | `/jogo/{id}/habilidade` | – | Golpe Furioso (Guerreiro) ou Bola de Fogo (Mago) |
| POST | `/jogo/{id}/curar` | – | **recuperar vida**: bebe a primeira poção do inventário |
| POST | `/jogo/{id}/descansar` | – | recupera 30 de vida (e 20 de mana), cenário limpo, uma vez por cenário |
| POST | `/jogo/{id}/usar-item/{posicao}` | posição 1, 2, 3... | usa um item usável (poção) |
| POST | `/jogo/{id}/equipar/{posicao}` | posição 1, 2, 3... | equipa uma arma do inventário |
| POST | `/jogo/{id}/avancar/{direcao}` | `esquerda` ou `direita` (também `e`/`d`, `1`/`2`) | **avança na árvore de decisão** |
| GET | `/personagens` | `?classe=GUERREIRO\|MAGO` e `?vivos=true\|false` (opcionais) | heróis criados (pela API ou pelo terminal) |
| GET | `/personagens/ranking` | – | heróis por ouro (desc) e, no empate, por vida |
| GET | `/personagens/{id}` | – | um herói: `{id, nome, classe, vida, vidaMaxima, mana, manaMaxima, ouro, vivo, habilidade, armaEquipada, inventario, valorInventario}` (`mana` só aparece para o Mago) |
| GET | `/personagens/{id}/inventario` | `?tipo=` (opcional) | inventário do herói |
| GET | `/mapa` | – | estrutura da árvore de decisão: `{altura, tamanho, finais, raiz}` |

`PartidaResponse` = `{id, situacao, encerrada, heroi, cenarioAtual, inimigoAtual, opcoesDeCaminho, caminhoPercorrido,
descansouNoCenario, inimigosDerrotados, missoes, ultimosEventos}`. `inimigoAtual` é `null` quando o cenário está limpo.

Erros sempre no formato `{"erro": "mensagem", "tipo": "NomeDaExcecao"}` (veja a [seção 6](#6-exceções)), inclusive os do
próprio Spring: rota inexistente (404), método errado, como `GET /jogo/1/atacar` (405), e corpo que não é JSON (415).
A única exceção é o 406 (cliente que não aceita JSON, ex.: `Accept: application/xml`), que volta sem corpo e não executa a ação.

### Arquivos prontos para a demonstração

- [`requests.http`](requests.http): abra no VS Code (extensão *REST Client*) ou no IntelliJ e clique em "Send Request".
- [`postman/aventura-solo.postman_collection.json`](postman/aventura-solo.postman_collection.json): importe no Postman
  (variável `baseUrl` = `http://localhost:8080`).

---

## 5. A árvore binária de decisão

O mapa é uma `ArvoreBinaria<Cenario>` (pacote `arvore`). Cada nó (`NoArvore<Cenario>`) guarda um cenário e o texto da
escolha que leva até ele. O filho da **esquerda** e o da **direita** são os dois caminhos possíveis. As folhas são os
4 finais. O mapa é montado em `MapaService.criarMapa()`, e cada partida recebe um mapa novo, com inimigos novos.

```
                             Floresta Sombria  (raiz, nível 1)
                  "Seguir a trilha do rio" /        \ "Subir a encosta rochosa"
                   Pântano Nebuloso (nível 2)        Caverna de Cristal (nível 2)
     "Explorar as ruínas" /    \ "Ir até a torre"    "Seguir o calor" /    \ "Descer aos túneis"
      Cripta Esquecida   Torre do Feiticeiro       Covil do Dragão      Mina Abandonada
        (FINAL 1)            (FINAL 2)                (FINAL 3)            (FINAL 4)
```

`altura() = 3`, `tamanho() = 7`, `folhas() = [Cripta Esquecida, Torre do Feiticeiro, Covil do Dragão, Mina Abandonada]`.

### Recursão (em `ArvoreBinaria`)

Cada método público chama uma versão privada que recebe um nó. O **caso base** é o nó `null` (subárvore vazia).

```java
// Altura = 1 (o próprio nó) + a maior altura entre as duas subárvores
private int altura(NoArvore<T> no) {
    if (no == null) {
        return 0;                                   // caso base: árvore vazia
    }
    int alturaEsquerda = altura(no.getEsquerda());  // chamada recursiva
    int alturaDireita = altura(no.getDireita());
    return 1 + Math.max(alturaEsquerda, alturaDireita);
}

// Tamanho = 1 (o próprio nó) + nós da esquerda + nós da direita
private int tamanho(NoArvore<T> no) {
    if (no == null) {
        return 0;
    }
    return 1 + tamanho(no.getEsquerda()) + tamanho(no.getDireita());
}
```

Exemplo de `altura`: as folhas (finais) têm filhos `null`, então valem `1 + max(0, 0) = 1`. O Pântano vale
`1 + max(1, 1) = 2` e a Floresta vale `1 + max(2, 2) = 3`.

- `preOrdem()`: visita o nó, depois a subárvore esquerda, depois a direita. Ordem: Floresta, Pântano, Cripta, Torre,
  Caverna, Covil, Mina. O `MissaoService.criarMissoes` usa essa lista para criar uma missão por cenário.
- `folhas()`: se o nó não tem filhos (`isFolha()`), ele entra na lista; se tem, a busca desce para a esquerda e depois para a direita.
- `buscar(Predicate<T>)`: procura no nó atual, depois à esquerda, depois à direita, e devolve um `Optional`.
  `buscar(no, criterio)` faz o mesmo só na subárvore de um nó: `Partida.cenarioDa(missao)` acha o cenário de cada missão
  e `Partida.isMissaoDeOutroCaminho(missao)` descobre se ela ficou num ramo que o herói não seguiu.
- Os filhos só são ligados por `inserirEsquerda`/`inserirDireita`, que não deixam sobrescrever um caminho já existente.
  Os métodos `definirEsquerda`/`definirDireita` de `NoArvore` são visíveis só dentro do pacote (encapsulamento).

### Como a partida navega

- `Partida` guarda o nó atual (`noAtual`), começando na raiz, e a lista `caminhoPercorrido`.
- `Direcao` é um enum (`ESQUERDA`, `DIREITA`). `Direcao.de("direita")` converte o texto digitado (aceita também
  `d`, `2`...) e lança `CaminhoInvalidoException` para textos inválidos.
- `NoArvore.filho(Direcao)` devolve o filho daquele lado.
- `Partida.avancar(Direcao)` desce um nível: `noAtual = noAtual.filho(direcao)`, registra o nome no caminho e libera o
  descanso de novo. Sem filho daquele lado → `CaminhoInvalidoException`.
- `Partida.getOpcoesDeCaminho()` monta as opções `esquerda`/`direita` a partir dos filhos do nó atual.
- `JogoService.avancar(id, direcao)` aplica as regras antes de mover: cenário final não avança, inimigos vivos
  bloqueiam o caminho e vida abaixo de 20 também.

---

## 6. Exceções

Todas ficam no pacote `exception` e estendem `JogoException` (abstrata, `extends RuntimeException`).
No terminal elas viram um aviso `⚠ mensagem`; na API, o `TratadorDeErros` (`@RestControllerAdvice`) converte em status HTTP.

| Exceção | Quando acontece | HTTP |
|---|---|---|
| `PersonagemNaoEncontradoException` | **Personagem inexistente**: `GET /personagens/{id}` com id que não existe | 404 |
| `PartidaNaoEncontradaException` | Partida inexistente: `/jogo/{id}` com id que não existe | 404 |
| `VidaInsuficienteException` | **Vida insuficiente**: Golpe Furioso com 15 de vida ou menos; avançar com menos de 20 de vida | 400 |
| `ItemIndisponivelException` | **Item indisponível**: nenhuma poção no inventário; posição sem item; arma fora do inventário | 400 |
| `ItemNaoUsavelException` | Usar uma arma ou relíquia como item; equipar algo que não é arma | 400 |
| `ManaInsuficienteException` | Bola de Fogo com menos de 20 de mana | 400 |
| `CaminhoInvalidoException` | Direção inválida (ex.: `norte`); avançar a partir de um cenário final | 400 |
| `AcaoInvalidaException` | Atacar sem inimigo; avançar com inimigos vivos; descansar em combate ou duas vezes; poção com vida cheia; classe, nome, `?situacao=` ou `?tipo=` inválido | 400 |
| `PartidaEncerradaException` | Qualquer ação em partida que já terminou (VITORIA ou DERROTA) | 409 |
| `HttpMessageNotReadableException` (Spring) | JSON malformado no `POST /jogo` | 400 |
| `MethodArgumentTypeMismatchException` (Spring) | Parâmetro com tipo errado: `/jogo/abc`, `/usar-item/x` | 400 |
| `NoResourceFoundException`, `HttpRequestMethodNotSupportedException`, `HttpMediaTypeNotSupportedException` (Spring) | Rota inexistente, método HTTP errado, corpo que não é JSON | 404, 405, 415 |
| Qualquer outra exceção | Erro inesperado (registrado no log) | 500 |

---