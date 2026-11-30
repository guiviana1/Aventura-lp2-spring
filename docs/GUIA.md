# Guia rápido: rodar, jogar, testar e acompanhar as requisições

Este guia reúne o essencial para usar o projeto no dia a dia e na apresentação. Os detalhes completos (história,
regras, todas as rotas e exemplos de resposta) estão no [README](../README.md).

**Pré-requisito:** JDK 21 (`java -version`). Não precisa instalar o Maven: o projeto traz o `mvnw`.
No Windows, troque `./mvnw` por `mvnw.cmd` e as barras `/` por `\` nos caminhos.

---

## 1. Rodar o jogo

O mesmo processo abre o **jogo no terminal** e a **API REST** em `http://localhost:8080`. Os dois compartilham a
mesma memória: uma partida criada no terminal aparece na API e vice-versa.

```bash
# Jeito mais rápido
./mvnw -q spring-boot:run

# Recomendado para jogar (sem o log do Maven na tela)
./mvnw -DskipTests package
java -jar target/aventura-spring-0.0.1-SNAPSHOT.jar
```

| Quero... | Comando |
|---|---|
| Só a API, sem o jogo no terminal (bom para usar o Postman) | `java -jar target/aventura-spring-0.0.1-SNAPSHOT.jar --aventura.cli.enabled=false` |
| Outra porta | `java -jar target/aventura-spring-0.0.1-SNAPSHOT.jar --server.port=9090` |
| Mesmas opções pelo Maven | `./mvnw spring-boot:run -Dspring-boot.run.arguments=--aventura.cli.enabled=false` |

**Encerrar:** opção **0) Sair** no menu principal (encerra o jogo e a API). No modo só API, use **Ctrl+C**.

**Windows:** rode `chcp 65001` antes do `java -jar` para os símbolos `⚠ → —` aparecerem corretamente.

## 2. Jogar no terminal

1. No menu principal escolha **1) Nova aventura**, digite o nome e a classe (1 = Guerreiro, 2 = Mago).
2. Em combate, os números das ações são sempre os mesmos:

   | Nº | Ação | Observação |
   |---|---|---|
   | 1 | Atacar | O inimigo revida se sobreviver |
   | 2 | Habilidade especial | Guerreiro: Golpe Furioso (custa vida). Mago: Bola de Fogo (custa mana) |
   | 3 | Beber poção | Recupera vida; em combate, gasta o turno |
   | 4 / 5 | Usar item / Equipar arma | Pela posição no inventário |
   | 6 | Descansar | Só com o cenário limpo, uma vez por cenário |
   | 7 | Escolher caminho | Esquerda ou direita: é a **árvore de decisão** |
   | 8–10 | Inventário, missões, mapa | Consultas (não gastam turno) |

3. Limpe o cenário, descanse se precisar e escolha o próximo caminho. São 7 cenários e 4 finais diferentes.
4. **2) Continuar aventura** retoma qualquer partida em andamento, inclusive as criadas pela API.

## 3. Rodar os testes

```bash
./mvnw test                                  # todos (224 testes, ~30 s)
./mvnw test -Dtest=GuerreiroTest             # uma classe
./mvnw test -Dtest='JogoServiceTest$Ataques' # um grupo @Nested (Ataques, Cura, Descanso, Movimentacao, FimDeJogo)
./mvnw clean verify                          # compila do zero, testa e gera o jar
```

No VS Code (com o *Extension Pack for Java*) ou no IntelliJ, também dá para clicar no ▶ ao lado de cada classe ou
método de teste. O resultado de cada classe fica em `target/surefire-reports/`.

Testes que o trabalho pede ("ataques, cura e movimentação"):

| Pedido | Onde ver |
|---|---|
| Ataques | `src/test/.../service/JogoServiceTest.java` → grupo `Ataques`; `GuerreiroTest`, `MagoTest`, `InimigoTest`, `CombatenteTest` (polimorfismo) |
| Cura | `JogoServiceTest` → grupos `Cura` e `Descanso`; `GuerreiroTest` (poções, vida máxima, sem poção) |
| Movimentação | `JogoServiceTest` → grupo `Movimentacao`; `PartidaTest`; `ArvoreBinariaTest` |
| API inteira | `controller/JogoControllerTest`, `PersonagemControllerTest`, `JogoCompletoTest` (uma partida até cada final) |
| Jogo no terminal | `cli/ConsoleJogoTest` |

## 4. Fazer as requisições e ver as respostas

Suba a aplicação (de preferência no modo só API) e use uma destas opções:

| Ferramenta | Arquivo | Como usar |
|---|---|---|
| **VS Code** (extensão *REST Client*, de Huachao Mao) | [`requests.http`](../requests.http) | Abra o arquivo e clique em **Send Request** acima de cada chamada. A resposta abre num painel ao lado. |
| **IntelliJ** (HTTP Client, já embutido) | [`requests.http`](../requests.http) | Clique no ▶ verde ao lado de cada chamada. |
| **Postman** | [`postman/aventura-solo.postman_collection.json`](../postman/aventura-solo.postman_collection.json) | *Import* → selecione o arquivo. A variável `baseUrl` já vem como `http://localhost:8080`. |
| **Terminal** | — | `curl -X POST localhost:8080/jogo -H 'Content-Type: application/json' -d '{"nomeHeroi":"Kael","classe":"MAGO"}'` |

O `requests.http` e a coleção do Postman seguem a mesma ordem: criar partida → atacar → curar → limpar a floresta →
descansar → avançar → consultar personagens → casos de erro. Rode as chamadas **em ordem, com o servidor recém-iniciado**
(os ids 1 e 2 assumem isso).

**O que olhar na resposta:** toda ação devolve o estado completo da partida. O campo `ultimosEventos` narra o que
aconteceu no turno (dano causado, revide, missão concluída, opções de caminho); `heroi`, `inimigoAtual` e
`opcoesDeCaminho` mostram o estado depois da ação. Erros sempre voltam como `{"erro": "...", "tipo": "NomeDaExcecao"}`.

## 5. Do pedido HTTP até o código

Todas as rotas estão em `src/main/java/lp2/aventura/spring/`. O caminho de uma requisição é sempre o mesmo:

```
Requisição HTTP → controller (só traduz a requisição) → service (regras do jogo) → model (personagens, inimigos, árvore)
                                     ↑
       Menu do terminal (cli/ConsoleJogo) chama exatamente os mesmos métodos de service
```

### Partidas: `controller/JogoController.java`

| Requisição | Método no controller | Service chamado | Onde está a regra |
|---|---|---|---|
| `POST /jogo` | `criar` (linha 41) | `JogoService.criarPartida` (l. 48) | `PersonagemService.criarHeroi`, `MapaService.criarMapa` (monta a árvore) |
| `GET /jogo` | `listar` (l. 49) | `JogoService.listarPartidas(situacao)` (l. 73) | filtro com stream |
| `GET /jogo/{id}` | `status` (l. 54) | `JogoService.buscar` (l. 80) | lança `PartidaNaoEncontradaException` |
| `GET /jogo/{id}/inventario` | `inventario` (l. 60) | `PersonagemService.inventarioPorTipo` (l. 92) | `Inventario.filtrar` (stream + lambda) |
| `GET /jogo/{id}/missoes` | `missoes` (l. 66) | `JogoService.buscar` | `Partida.getMissoes` |
| `GET /jogo/{id}/cenario` | `cenario` (l. 71) | `JogoService.buscar` | `Partida.getCenarioAtual` |
| `GET /jogo/{id}/mapa` | `mapa` (l. 76) | `JogoService.buscar` | `dto/MapaResponse` percorre a árvore recursivamente |
| `POST /jogo/{id}/atacar` | `atacar` (l. 81) | `JogoService.atacar` (l. 88) | `BatalhaService.turnoDeAtaque` (l. 32) → `Guerreiro.atacar` / `Mago.atacar` (polimorfismo) → `BatalhaService.revideDoInimigo` (l. 49) → `Goblin/Esqueleto/Lobo/Troll/Dragao.atacar` |
| `POST /jogo/{id}/habilidade` | `usarHabilidade` (l. 86) | `JogoService.usarHabilidade` (l. 96) | `BatalhaService.turnoDeHabilidade` (l. 41) → `Guerreiro.usarHabilidade` (**VidaInsuficienteException**) / `Mago.usarHabilidade` (ManaInsuficienteException) |
| `POST /jogo/{id}/curar` | `curar` (l. 92) | `JogoService.curar` (l. 105) | `Personagem.beberPocao` (l. 125; **ItemIndisponivelException** sem poção) |
| `POST /jogo/{id}/descansar` | `descansar` (l. 97) | `JogoService.descansar` (l. 118) | `Personagem.descansar` (l. 72), sobrescrito em `Mago.descansar` |
| `POST /jogo/{id}/usar-item/{posicao}` | `usarItem` (l. 102) | `JogoService.usarItem` (l. 136) | `PersonagemService.usarItem` → `Personagem.usarItem` → `Pocao.usar` |
| `POST /jogo/{id}/equipar/{posicao}` | `equipar` (l. 107) | `JogoService.equipar` (l. 148) | `PersonagemService.equipar` (l. 112) |
| `POST /jogo/{id}/avancar/{direcao}` | `avancar` (l. 113) | `JogoService.avancar` (l. 158) | `Direcao.de` → `Partida.avancar` (l. 57) → `NoArvore.filho(direcao)` (**árvore binária**) |

### Personagens: `controller/PersonagemController.java`

| Requisição | Método no controller | Service chamado |
|---|---|---|
| `GET /personagens?classe=&vivos=` | `listar` (l. 28) | `PersonagemService.filtrar` (l. 68): stream com `filter` e lambdas |
| `GET /personagens/ranking` | `ranking` (l. 36) | `PersonagemService.ranking` (l. 76): `sorted` com `Comparator` |
| `GET /personagens/{id}` | `buscar` (l. 41) | `PersonagemService.buscar` (l. 83): lança **PersonagemNaoEncontradoException** |
| `GET /personagens/{id}/inventario` | `inventario` (l. 46) | `PersonagemService.inventarioPorTipo` (l. 92) |

### Mapa: `controller/MapaController.java`

| Requisição | Método no controller | Service chamado |
|---|---|---|
| `GET /mapa` | `estrutura` (l. 21) | `MapaService.criarMapa` (l. 33); `altura`, `tamanho` e `folhas` vêm de `arvore/ArvoreBinaria` |

### Erros: `controller/TratadorDeErros.java`

Toda exceção do jogo herda de `exception/JogoException`. O método `regraDoJogo` (l. 41) converte cada uma em status
HTTP: **404** para partida ou personagem inexistente, **409** para partida encerrada e **400** para as demais regras
(vida insuficiente, item indisponível, caminho inválido...). Os outros métodos da classe tratam erros do próprio
Spring (rota inexistente, método errado, JSON inválido) no mesmo formato.

### O mesmo fluxo no terminal: `cli/ConsoleJogo.java`

| Ação no menu | Linha | Chama |
|---|---|---|
| Nova aventura | 146 | `jogoService.criarPartida` |
| 1 Atacar / 2 Habilidade / 3 Poção | 385–390 | `jogoService.atacar` / `usarHabilidade` / `curar` |
| 6 Descansar | 396 | `jogoService.descansar` |
| 7 Escolher caminho | 438 | `jogoService.avancar` |
| 4 Usar item / 5 Equipar | 453 / 463 | `jogoService.usarItem` / `equipar` |
| Consultar personagens | 218–262 | `personagemService.listar` / `filtrar` / `ranking` / `buscar` |
| Ver mapa | 270 | `mapaService.criarMapa` |

Os números de linha valem para a versão entregue; se o código mudar, use a busca do editor pelo nome do método.
