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

## Sumário

1. [A história](#1-a-história)
2. [Como executar](#2-como-executar)
3. [Como jogar no terminal](#3-como-jogar-no-terminal)
4. [API REST](#4-api-rest)
5. [A árvore binária de decisão](#5-a-árvore-binária-de-decisão)
6. [Exceções](#6-exceções)
7. [Estrutura de pacotes](#7-estrutura-de-pacotes)
8. [Requisitos do trabalho → onde estão no código](#8-requisitos-do-trabalho--onde-estão-no-código)
9. [Testes](#9-testes)
10. [Roteiro de apresentação (6 minutos)](#10-roteiro-de-apresentação-6-minutos)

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

### Opções úteis

| O que | `java -jar` | `spring-boot:run` |
|---|---|---|
| Trocar a porta | `java -jar target/aventura-spring-0.0.1-SNAPSHOT.jar --server.port=9090` | `./mvnw spring-boot:run -Dspring-boot.run.arguments=--server.port=9090` |
| Só a API (sem o jogo no terminal) | `java -jar target/aventura-spring-0.0.1-SNAPSHOT.jar --aventura.cli.enabled=false` | `./mvnw spring-boot:run -Dspring-boot.run.arguments=--aventura.cli.enabled=false` |

A propriedade `aventura.cli.enabled` fica em `src/main/resources/application.properties` (padrão `true`).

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

### Durante a partida

A cada turno aparece um painel com o cenário, a barra de vida (e de mana, para o Mago), a arma, o ouro, as poções e o
inimigo atual com a vida dele. Depois vêm os eventos narrados do turno e as opções:

```
================================================================
  Partida #1 | Floresta Sombria
  Kael, o Guerreiro
    Vida [####################] 120/120
    Arma: Espada Curta (+3) | Ouro: 0 | Poções: 2
  Inimigo: Goblin Batedor (dano 5) — e mais 1 depois dele
    Vida [####################] 25/25
================================================================
  ...eventos...

  1) Atacar Goblin Batedor
  2) Habilidade especial: Golpe Furioso (custa 15 de vida)
  3) Beber poção de cura (2 no inventário)
  4) Usar item
  5) Equipar arma
  8) Inventário   9) Missões   10) Mapa   0) Voltar ao menu (a partida fica salva)
```

Os números são **fixos**: cada tecla faz sempre a mesma coisa, e só aparecem as opções que valem no momento.

| Nº | Opção | Quando aparece |
|---|---|---|
| 1 | Atacar | em combate |
| 2 | Habilidade especial (mostra o custo) | em combate |
| 3 | Beber poção de cura | sempre |
| 4 | Usar item (pede a posição) | sempre |
| 5 | Equipar arma (pede a posição) | sempre (não gasta turno) |
| 6 | Descansar | cenário limpo |
| 7 | Escolher o caminho e seguir viagem | cenário limpo |
| 8, 9, 10 | Inventário, Missões, Mapa | sempre (só consultam, não gastam turno) |

- Apertar **1** depois que o último inimigo caiu não faz o herói andar: aparece
  `⚠ Não há inimigos aqui. Descanse (6) ou escolha o caminho (7).`
- A opção **7** abre a escolha da árvore de decisão (a escolha não pode ser desfeita; Enter cancela):

```
Para onde seguir? (a escolha não pode ser desfeita)
  1) esquerda — Seguir a trilha do rio → Pântano Nebuloso
  2) direita — Subir a encosta rochosa → Caverna de Cristal
Caminho (1 = esquerda, 2 = direita, Enter = cancelar):
```

- **Missões** marca `[x]` concluída, `[ ]` pendente e `[-]` missão de um ramo que você não seguiu.
- **Mapa** marca os cenários visitados e "<== você está aqui".
- **0) Voltar ao menu**: a partida fica salva e pode ser retomada em "Continuar aventura" (ou pela API).
- Ações inválidas não derrubam o jogo: aparecem como um aviso `⚠ ...` (por exemplo
  `⚠ Mana insuficiente para Bola de Fogo: precisa de 20, tem 10. Ataques normais recuperam mana.`).
- No fim aparece a tela de **VITÓRIA** ou **FIM DE JOGO** com o caminho percorrido, o ouro, os inimigos derrotados,
  o valor do inventário e as missões concluídas do caminho percorrido (ex.: `Missões concluídas: 3/3 do caminho percorrido`).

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

### Fluxo completo com curl

Suba só a API para não misturar com o terminal: `java -jar target/aventura-spring-0.0.1-SNAPSHOT.jar --aventura.cli.enabled=false`.

```bash
# 1. Criar a partida (201 + Location: /jogo/1)
curl -i -X POST http://localhost:8080/jogo \
  -H "Content-Type: application/json" \
  -d '{"nomeHeroi": "Kael", "classe": "GUERREIRO"}'

# 2. Atacar o Goblin Batedor (ele revida)
curl -X POST http://localhost:8080/jogo/1/atacar
#  "ultimosEventos": ["Kael golpeou Goblin Batedor com Espada Curta. Dano causado: 15",
#                     "Goblin Batedor atacou Kael. Dano recebido: 5", "Vida de Kael: 115/120", ...]

# 3. Recuperar vida com uma poção (em combate, o inimigo aproveita para revidar)
curl -X POST http://localhost:8080/jogo/1/curar

# 4. Habilidade especial e mais ataques até limpar a Floresta
curl -X POST http://localhost:8080/jogo/1/habilidade
curl -X POST http://localhost:8080/jogo/1/atacar
curl -X POST http://localhost:8080/jogo/1/atacar
#  "Goblin da Floresta foi derrotado.", "Missão concluída: Problemas na Floresta",
#  "Floresta Sombria está livre! Escolha seu caminho:",
#  "esquerda: Seguir a trilha do rio → Pântano Nebuloso", "direita: Subir a encosta rochosa → Caverna de Cristal"

# 5. Descansar e avançar na árvore de decisão
curl -X POST http://localhost:8080/jogo/1/descansar
curl -X POST http://localhost:8080/jogo/1/avancar/direita
curl http://localhost:8080/jogo/1/cenario            # Caverna de Cristal, Troll da Caverna
curl http://localhost:8080/jogo/1/mapa               # visitado/atual marcados

# 6. Consultas
curl "http://localhost:8080/jogo/1/inventario?tipo=pocao"
curl http://localhost:8080/jogo/1/missoes
curl "http://localhost:8080/jogo?situacao=EM_ANDAMENTO"
curl "http://localhost:8080/personagens?classe=GUERREIRO&vivos=true"
curl http://localhost:8080/personagens/ranking
curl http://localhost:8080/personagens/1
curl http://localhost:8080/mapa

# 7. Erros
curl http://localhost:8080/personagens/42
#  404 {"erro":"Personagem 42 não encontrado.","tipo":"PersonagemNaoEncontradoException"}
curl http://localhost:8080/jogo/99
#  404 {"erro":"Partida 99 não encontrada.","tipo":"PartidaNaoEncontradaException"}
curl -X POST http://localhost:8080/jogo/1/usar-item/9
#  400 {"erro":"Não existe item na posição 9.","tipo":"ItemIndisponivelException"}
curl -X POST http://localhost:8080/jogo/1/equipar/2
#  400 {"erro":"Poção de Cura não é uma arma.","tipo":"ItemNaoUsavelException"}
curl -X POST http://localhost:8080/jogo/1/avancar/norte
#  400 {"erro":"Direção inválida: norte. Use esquerda ou direita.","tipo":"CaminhoInvalidoException"}
curl -X POST http://localhost:8080/jogo/1/avancar/esquerda      # com o Troll vivo
#  400 {"erro":"Derrote Troll da Caverna antes de avançar.","tipo":"AcaoInvalidaException"}
curl -X POST http://localhost:8080/jogo -H "Content-Type: application/json" -d '{"classe": "ARQUEIRO"}'
#  400 {"erro":"Classe inválida: ARQUEIRO. Use GUERREIRO ou MAGO.","tipo":"AcaoInvalidaException"}
curl "http://localhost:8080/jogo?situacao=GANHOU"
#  400 {"erro":"Situação inválida: GANHOU. Use EM_ANDAMENTO, VITORIA ou DERROTA.","tipo":"AcaoInvalidaException"}
curl http://localhost:8080/jogo/1/atacar                         # GET em vez de POST
#  405 {"erro":"Método GET não é aceito nesta rota. Use POST.","tipo":"HttpRequestMethodNotSupportedException"}
```

No Windows (PowerShell), use `curl.exe` e aspas duplas escapadas no JSON, ou use o `requests.http` / Postman.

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

## 7. Estrutura de pacotes

```
src/main/java/lp2/aventura/spring
├── AventuraSpringApplication.java   ponto de entrada (@SpringBootApplication)
├── arvore/        ArvoreBinaria<T>, NoArvore<T>, Direcao              árvore binária de decisão
├── cli/           ConsoleJogo (menus e laço da partida),              jogo no terminal
│                  TelaJogo (painel, mapa, inventário), JogoCliRunner
├── config/        JogoConfig (@Bean Random), AvisoModoApi             configuração do Spring
├── controller/    JogoController, PersonagemController,               API REST
│                  MapaController, TratadorDeErros
│   └── dto/       NovaPartidaRequest, PartidaResponse, PartidaResumoResponse, PersonagemResponse,
│                  ItemResponse, InimigoResponse, CenarioResponse, MissaoResponse, MapaResponse,
│                  NoMapaResponse, ErroResponse                        formato do JSON (records)
├── exception/     JogoException e subclasses                          erros do jogo
├── model/         Combatente (interface), Partida, SituacaoPartida
│   ├── personagem/  Personagem (abstrata), Guerreiro, Mago, ClassePersonagem
│   ├── inimigo/     Inimigo (abstrata), Goblin, Esqueleto, Lobo, Troll, Dragao
│   ├── item/        Item (abstrata), Arma, Pocao, Reliquia, Usavel (interface), Inventario<T>
│   ├── cenario/     Cenario
│   └── missao/      Missao, EstadoMissao
└── service/       JogoService, BatalhaService, PersonagemService,     regras de negócio
                   MissaoService, MapaService
```

O terminal (`cli`) e a API (`controller`) são só "telas": os dois chamam os mesmos métodos dos services, por isso
compartilham as partidas. `JogoService` guarda as partidas num `ConcurrentHashMap` e usa `synchronized (partida)` nas
ações, porque a thread do terminal e as threads HTTP podem mexer na mesma partida. O terminal usa a mesma trava ao
desenhar o painel, para não mostrar uma partida "pela metade" enquanto a API joga um turno.

---

## 8. Requisitos do trabalho → onde estão no código

### Requisitos funcionais

| # | Requisito | Onde |
|---|---|---|
| 1 | Reaproveitar/melhorar as classes existentes | `Personagem`, `Inimigo`, `Goblin`, `Esqueleto`, `Item`, `Arma`, `Pocao`, `Usavel`, `Inventario`, `Missao`, `EstadoMissao`, `Partida`, `BatalhaService` (`garantirEmAndamento`, `turnoDeAtaque`, `revideDoInimigo`), `MissaoService.concluir`, `JogoController` e `TratadorDeErros` foram mantidos, movidos para subpacotes e ampliados (ex.: `Personagem` virou abstrata, `Inventario` ganhou `filtrar`/`doTipo`, `Missao` aceita vários itens de recompensa) |
| 2 | Personagens, inimigos, itens e ao menos 3 cenários | `Guerreiro`, `Mago`; `Goblin`, `Esqueleto`, `Lobo`, `Troll`, `Dragao`; `Arma`, `Pocao`, `Reliquia`; 7 `Cenario` em `MapaService.criarMapa()` |
| 3a | Encapsulamento | Atributos `private` em `Personagem`, `Inimigo`, `Partida`, `Cenario`; vida só muda por `receberDano`/`curar`/`sacrificarVida` (`protected`); o `Inventario` do herói não sai de `Personagem` (`getItens()` devolve uma cópia; itens só entram e saem por `adicionarItem`/`usarItem`/`beberPocao`); `Partida.getMissoes()`, `getCaminhoPercorrido()` devolvem cópias; `NoArvore.definirEsquerda/definirDireita` são package-private |
| 3b | Herança | `Guerreiro` e `Mago` estendem `Personagem`; `Goblin`, `Esqueleto`, `Lobo`, `Troll`, `Dragao` estendem `Inimigo`; `Arma`, `Pocao`, `Reliquia` estendem `Item`; exceções estendem `JogoException` |
| 3c | Polimorfismo (formas diferentes de atacar) | `atacar(Combatente)` sobrescrito em `Guerreiro` (espada), `Mago` (Rajada Arcana + mana) e em cada inimigo; `usarHabilidade` (Golpe Furioso × Bola de Fogo); `descansar` (o `Mago` sobrescreve para recuperar mana) e `getCustoHabilidade`; `BatalhaService.turnoDeAtaque` chama `partida.getHeroi().atacar(inimigo)` e `JogoService.descansar` chama `heroi.descansar(30)` sem saber a classe (nenhum `instanceof`) |
| 3d | Interfaces | `Combatente` (implementada por `Personagem` e `Inimigo`), `Usavel` (implementada por `Pocao`) |
| 4 | Collections | `Inventario<T>` (`List`), `PersonagemService.personagens` (`Map<Long, Personagem>`), `JogoService.partidas` (`Map<Long, Partida>`), `Cenario.inimigos`, `Partida.missoes`/`caminhoPercorrido`, `Partida.getOpcoesDeCaminho()` (`LinkedHashMap`) |
| 5 | Streams e lambdas (filtrar itens e personagens) | `Inventario.filtrar/buscarPrimeiro/doTipo/ordenar`; `Personagem.getPocoes` (usa `Inventario.doTipo`), `filtrarItens` (usa `Inventario.filtrar`), `getValorInventario`, `beberPocao`; `PersonagemService.filtrar`, `ranking`, `inventarioPorTipo`; `JogoService.listarPartidas(SituacaoPartida)`; `Cenario.getInimigoAtual/getInimigosVivos/isLimpo`; `Partida.missaoDe`, `getInimigosDerrotados`; `MissaoService.criarMissoes` |
| 6 | Spring Boot executa a aplicação | `AventuraSpringApplication` (`@SpringBootApplication`), services com `@Service` e injeção pelo construtor, `JogoConfig` (`@Bean Random`), `JogoCliRunner` (`CommandLineRunner` + `@ConditionalOnProperty`) |
| 7 | API REST: atacar, recuperar vida, consultar personagens, avançar | `JogoController.atacar` (`POST /jogo/{id}/atacar`), `curar`/`descansar` (`POST /jogo/{id}/curar`, `/descansar`), `PersonagemController.listar/ranking/buscar` (`GET /personagens...`), `JogoController.avancar` (`POST /jogo/{id}/avancar/{direcao}`) |
| 8 | Árvore binária de decisão | `ArvoreBinaria`, `NoArvore`, `Direcao`; `MapaService.criarMapa`; `Partida.avancar`, `getOpcoesDeCaminho`; `JogoService.avancar`; `GET /mapa`, `GET /jogo/{id}/mapa` |
| 9 | Exceções: personagem inexistente, vida insuficiente, item indisponível | `PersonagemNaoEncontradoException` (`PersonagemService.buscar`), `VidaInsuficienteException` (`Personagem.sacrificarVida`, `JogoService.avancar`), `ItemIndisponivelException` (`Personagem.beberPocao`, `itemNaPosicao`, `equipar`), tratadas em `TratadorDeErros` e em `ConsoleJogo` |
| 10 | Pacotes por responsabilidade | `model` (+ subpacotes), `service`, `controller` (+ `dto`), `cli`, `arvore`, `exception`, `config` |
| 11 | Projeto Maven + README | `pom.xml`, `mvnw`/`mvnw.cmd`, este `README.md` |
| + | Testes de ataques, cura e movimentação | `GuerreiroTest`, `MagoTest`, `JogoServiceTest` (grupos Ataques, Cura, Descanso, Movimentação), `JogoControllerTest` (seção 9) |
| + | Jogo inteiro jogável no terminal | `ConsoleJogo`, `TelaJogo`, `JogoCliRunner` |

### Aplicação dos conteúdos

| Conteúdo | Onde aparece |
|---|---|
| Classes e objetos | `Partida`, `Cenario`, `Missao`, `Personagem`... criados pelos services (`JogoService.criarPartida`, `PersonagemService.criarHeroi`, `MapaService.criarMapa`) |
| Encapsulamento | atributos privados, getters sem setters públicos, cópias defensivas, `protected` em `sacrificarVida`/`getBonusArma`/`golpear`/`regenerar` |
| Herança | `Personagem` → `Guerreiro`/`Mago`; `Inimigo` → 5 tipos; `Item` → `Arma`/`Pocao`/`Reliquia`; `JogoException` → 9 exceções |
| Polimorfismo | `Combatente.atacar` com 7 implementações; `Personagem.usarHabilidade`, `descansar`, `getCustoHabilidade`; `Item.getDescricao`; `CombatenteTest` mostra a mesma referência causando danos diferentes |
| Classes abstratas e interfaces | `Personagem`, `Inimigo`, `Item`, `JogoException` (abstratas); `Combatente`, `Usavel` (interfaces) |
| Enums | `ClassePersonagem`, `Direcao`, `SituacaoPartida`, `EstadoMissao` |
| Exceções | pacote `exception`, `TratadorDeErros` (`@ExceptionHandler`), avisos no `ConsoleJogo` |
| Generics | `Inventario<T>`, `ArvoreBinaria<T>`, `NoArvore<T>`, `Inventario.doTipo(Class<R>)` |
| Collections | `List`, `Map`/`ConcurrentHashMap`, `LinkedHashMap`, `Optional` |
| Streams e lambdas | `filter`, `map`, `mapToInt().sum()`, `sorted(Comparator...)`, `findFirst`, `noneMatch`, `flatMap`, `Collectors.joining`, `Predicate` como parâmetro, referências de método (`Personagem::getOuro`, `Inimigo::isVivo`) |
| Recursão / árvores binárias | `ArvoreBinaria.altura`, `tamanho`, `preOrdem`, `folhas`, `buscar` |
| Maven | `pom.xml` com o parent `spring-boot-starter-parent`, wrapper `mvnw`, `./mvnw test`, `./mvnw package` |
| Spring Boot | `@SpringBootApplication`, `@Service`, `@Configuration`/`@Bean`, `@Component`, injeção pelo construtor, `application.properties` |
| API REST | `@RestController`, `@GetMapping`/`@PostMapping`, `@PathVariable`, `@RequestParam`, `@RequestBody`, `ResponseEntity.created` (201), DTOs como `record` |
| Testes | JUnit 5 (`@Test`, `@Nested`, `@DisplayName`, `@ParameterizedTest`), AssertJ, MockMvc (`@SpringBootTest` + `@AutoConfigureMockMvc`) |

---

## 9. Testes

```bash
./mvnw test              # Linux / macOS
mvnw.cmd test            # Windows
./mvnw clean verify      # compila, testa e empacota
```

São **224 testes**, todos passando. Os testes de unidade montam os services à mão, sem Spring, e usam um `Random`
fixo (`RandomFixo`) para que o ataque duplo do Goblin não deixe os números aleatórios. Os testes com Spring usam
`@SpringBootTest(properties = "aventura.cli.enabled=false")` para não abrir o jogo no terminal durante o build.

| Classe de teste | Testes | O que verifica |
|---|---|---|
| `model/personagem/GuerreiroTest` | 21 | **Ataques** (12 + bônus da arma), Golpe Furioso (custo de vida, dano, `VidaInsuficienteException`), **cura** (limite da vida máxima, poção consumida, sem poção → `ItemIndisponivelException`, vida cheia recusada), inventário e encapsulamento (lista é cópia, equipar só a arma que está no inventário) |
| `model/personagem/MagoTest` | 11 | Rajada Arcana (9 + metade do bônus, recupera mana), Bola de Fogo (custo de mana, `ManaInsuficienteException`), `recuperarMana`, poções |
| `model/personagem/ClassePersonagemTest` | 8 | `ClassePersonagem.de` com textos válidos, vazios e inválidos |
| `model/CombatenteTest` | 3 | Polimorfismo: a mesma referência `Combatente` causa danos diferentes conforme a classe |
| `model/PartidaTest` | 9 | Partida e cenário: opções de caminho, `avancar`, `CaminhoInvalidoException`, inimigo atual, vitória/derrota |
| `model/inimigo/InimigoTest` | 11 | Comportamento de cada inimigo (Goblin, Esqueleto, Lobo, Troll, Dragão) |
| `model/item/InventarioTest` | 8 | `filtrar`, `buscarPrimeiro`, `doTipo`, `ordenar`, `procurar`/`remover` |
| `arvore/ArvoreBinariaTest` | 27 | `altura`, `tamanho`, `preOrdem`, `folhas`, `buscar` (na árvore toda e numa subárvore), não sobrescrever filhos, `filho(Direcao)`, `Direcao.de` |
| `service/MapaServiceTest` | 8 | 7 cenários, altura 3, 4 finais, inimigos novos a cada mapa |
| `service/MissaoServiceTest` | 3 | Uma missão por cenário, recompensas, pagamento único |
| `service/PersonagemServiceTest` | 14 | Criação dos heróis, `PersonagemNaoEncontradoException`, filtros com streams, ranking, inventário |
| `service/JogoServiceTest` | 40 | Grupos **Ataques**, **Cura**, Descanso, **Movimentação pela árvore de decisão** (inclusive missões de outros ramos) e Fim de jogo (as 4 rotas até a vitória, `PartidaEncerradaException` depois do fim) |
| `controller/JogoControllerTest` | 34 | Todas as rotas `/jogo` via MockMvc, status HTTP e corpo dos erros (inclusive 404/405/415/406 do Spring) |
| `controller/PersonagemControllerTest` | 7 | `/personagens`, filtros, ranking, 404 |
| `controller/MapaControllerTest` | 1 | `/mapa` com altura, tamanho e finais |
| `controller/JogoCompletoTest` | 4 | Uma partida inteira pela API até a VITÓRIA, uma para cada final |
| `cli/ConsoleJogoTest` | 14 | O jogo no terminal com entrada simulada: combate, poção, descanso, números fixos do menu (atacar com o cenário limpo não anda), escolha de caminho com cancelamento, avisos de erro, mapa, continuar partida criada "pela API", tela de vitória |
| `AventuraSpringApplicationTests` | 1 | O contexto Spring sobe |

---

## 10. Roteiro de apresentação (6 minutos)

Sugestão para um grupo de 4 pessoas (ajuste os nomes). Antes de começar: `./mvnw -DskipTests package`, um terminal com
o jogo aberto (`java -jar target/aventura-spring-0.0.1-SNAPSHOT.jar`) e o `requests.http` (ou o Postman) aberto.

| Tempo | Quem | O que mostrar |
|---|---|---|
| 0:00 – 0:45 | Pessoa 1 | **História e evolução**: a maldição de Pedravale, as duas classes, os 7 cenários e 4 finais. O que veio da Unidade 1 (`Personagem`, `Inimigo`, `Item`, `Inventario`, `Missao`, `Partida`, services) e o que foi adicionado. Mostrar a estrutura de pacotes (seção 7). |
| 0:45 – 2:15 | Pessoa 2 | **Jogo no terminal**: Nova aventura (Guerreiro), atacar, usar o Golpe Furioso, beber poção, limpar a Floresta, ver a missão concluída, escolher um caminho, abrir o Mapa ("você está aqui"). Mostrar um aviso de erro (ex.: descansar duas vezes). Apontar no código o polimorfismo: `Guerreiro.atacar` × `Mago.atacar` × `Esqueleto.atacar`, e `Mago.descansar` sobrescrevendo `Personagem.descansar`. |
| 2:15 – 3:45 | Pessoa 3 | **API REST** com o `requests.http`: `POST /jogo` (201), `/atacar`, `/curar`, `/avancar/direita`, `GET /personagens?classe=GUERREIRO&vivos=true`, `/personagens/ranking`. Depois os erros: `/personagens/42` (404, **personagem inexistente**), `/usar-item/9` (400, **item indisponível**), `/avancar/norte` (400). A **vida insuficiente** depende do andamento da luta, então abra o teste `JogoServiceTest` → "Golpe Furioso com pouca vida lança VidaInsuficienteException" (ou `JogoControllerTest.naoAvancaComVidaInsuficiente`) para mostrar a terceira exceção pedida. Mostrar que a partida criada pela API aparece em "Continuar aventura" no terminal. Código: `JogoController`, `TratadorDeErros`, streams em `PersonagemService.filtrar`. |
| 3:45 – 5:00 | Pessoa 4 | **Árvore binária**: `GET /mapa` ou a opção 4 do menu. Explicar `altura` e `tamanho` recursivos (seção 5), `folhas` = finais, e como `Partida.avancar(Direcao)` desce um nível com `noAtual.filho(direcao)`. |
| 5:00 – 6:00 | Pessoa 1 | **Testes**: rodar `./mvnw test` (ou mostrar o resultado já pronto) e abrir `JogoServiceTest` nos grupos Ataques, Cura e Movimentação. Fechar com a tabela de requisitos (seção 8). |

Dica: deixe o `./mvnw test` rodado antes da apresentação (ele leva cerca de 20 a 30 segundos) para não perder tempo.
