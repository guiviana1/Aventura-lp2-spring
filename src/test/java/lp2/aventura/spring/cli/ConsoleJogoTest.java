package lp2.aventura.spring.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Random;
import lp2.aventura.spring.arvore.Direcao;
import lp2.aventura.spring.model.Partida;
import lp2.aventura.spring.model.SituacaoPartida;
import lp2.aventura.spring.model.inimigo.Inimigo;
import lp2.aventura.spring.model.personagem.ClassePersonagem;
import lp2.aventura.spring.model.personagem.Guerreiro;
import lp2.aventura.spring.model.personagem.Personagem;
import lp2.aventura.spring.service.BatalhaService;
import lp2.aventura.spring.service.JogoService;
import lp2.aventura.spring.service.MapaService;
import lp2.aventura.spring.service.MissaoService;
import lp2.aventura.spring.service.PersonagemService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// Joga pelo terminal com entradas roteirizadas e confere a saída
class ConsoleJogoTest {
    private JogoService jogoService;
    private PersonagemService personagemService;
    private MapaService mapaService;
    private ConsoleJogo console;
    private String saida;

    @BeforeEach
    void prepararServicos() {
        // Random com semente fixa: os goblins sempre se comportam igual
        mapaService = new MapaService(new Random(42));
        MissaoService missaoService = new MissaoService();
        personagemService = new PersonagemService();
        BatalhaService batalhaService = new BatalhaService(missaoService, mapaService);
        jogoService = new JogoService(personagemService, missaoService, batalhaService, mapaService);
    }

    private void jogar(String... linhas) {
        String roteiro = String.join("\n", linhas) + "\n";
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        console = new ConsoleJogo(jogoService, personagemService, mapaService,
            new ByteArrayInputStream(roteiro.getBytes(StandardCharsets.UTF_8)),
            new PrintStream(bytes, true, StandardCharsets.UTF_8));
        console.executar();
        saida = bytes.toString(StandardCharsets.UTF_8);
    }

    @Test
    void ataquesLimpamAFlorestaEEscolhaDeCaminhoMoveOHeroi() {
        // Classe 1, depois 4 ataques de 15 derrubam os dois goblins (25 e 30 de vida); 7 = escolher caminho, 1 = esquerda
        jogar("1", "Kael", "1", "1", "1", "1", "1", "7", "1", "1", "0", "0");

        assertTrue(saida.contains("Kael golpeou Goblin Batedor com Espada Curta. Dano causado: 15"));
        assertTrue(saida.contains("Goblin da Floresta foi derrotado."));
        assertTrue(saida.contains("Missão concluída: Problemas na Floresta"));
        assertTrue(saida.contains("7) Escolher o caminho e seguir viagem"));
        assertTrue(saida.contains("1) esquerda — Seguir a trilha do rio → Pântano Nebuloso"));
        assertTrue(saida.contains("--- Pântano Nebuloso ---"));
        assertTrue(saida.contains("Atacar Lobo do Pântano"));

        Partida partida = jogoService.buscar(1);
        assertEquals(List.of(MapaService.FLORESTA, MapaService.PANTANO), partida.getCaminhoPercorrido());
        assertEquals(2, partida.getInimigosDerrotados());
        assertTrue(console.isEncerradoPeloJogador());
    }

    @Test
    void atacarDepoisDoUltimoInimigoNaoEscolheCaminho() {
        // O 5º "1" chega com a Floresta já limpa: vira aviso, e o herói continua no mesmo lugar
        jogar("1", "Kael", "1", "1", "1", "1", "1", "1", "2", "0", "0");

        assertTrue(saida.contains("⚠ Não há inimigos aqui. Descanse (6) ou escolha o caminho (7)."));
        assertEquals(List.of(MapaService.FLORESTA), jogoService.buscar(1).getCaminhoPercorrido());
    }

    @Test
    void escolhaDeCaminhoPodeSerCancelada() {
        long id = jogoService.criarPartida("Kael", ClassePersonagem.GUERREIRO).getId();
        while (jogoService.buscar(id).getInimigoAtual() != null) {
            jogoService.atacar(id);
        }
        // 7 abre a escolha, Enter cancela; depois 7 e "norte" (inválido)
        jogar("2", String.valueOf(id), "7", "", "7", "norte", "0", "0");

        assertTrue(saida.contains("Para onde seguir? (a escolha não pode ser desfeita)"));
        assertTrue(saida.contains("⚠ Direção inválida: norte. Use esquerda ou direita."));
        assertEquals(MapaService.FLORESTA, jogoService.buscar(id).getCenarioAtual().getNome());
    }

    @Test
    void beberPocaoRecuperaVida() {
        // Ataca uma vez (o goblin revida) e bebe uma poção
        jogar("1", "Kael", "1", "1", "3", "0", "0");

        Personagem heroi = jogoService.buscar(1).getHeroi();
        assertTrue(saida.contains("Kael usou Poção de Cura e recuperou"));
        assertEquals(1, heroi.getPocoes().size());
        assertTrue(saida.contains("Beber poção de cura (1 no inventário)"));
    }

    @Test
    void descansarEAvancarComOCenarioLimpo() {
        long id = jogoService.criarPartida("Kael", ClassePersonagem.GUERREIRO).getId();
        while (jogoService.buscar(id).getInimigoAtual() != null) {
            jogoService.atacar(id);
        }
        // 6 = descansar, 6 de novo = já descansou (aviso), 7 + 2 = seguir à direita, 9 = missões
        jogar("2", String.valueOf(id), "6", "6", "7", "2", "9", "0", "0");

        assertTrue(saida.contains("Kael acende uma fogueira e descansa."));
        assertTrue(saida.contains("⚠ Você já descansou neste cenário."));
        assertTrue(saida.contains("--- Caverna de Cristal ---"));
        assertEquals(MapaService.CAVERNA, jogoService.buscar(id).getCenarioAtual().getNome());
        assertTrue(saida.contains("[x] Problemas na Floresta"));
        assertTrue(saida.contains("[ ] O Gigante de Cristal"));
        assertTrue(saida.contains("[-] Uivos na Névoa"));
    }

    @Test
    void entradasInvalidasViramAvisosSemDerrubarOJogo() {
        jogar("abc", "9",
            "1", "", "7", "",     // nome vazio vira Kael; classe 7 é inválida; Enter = Guerreiro
            "42", "x",            // opções inválidas dentro da partida
            "6",                  // descansar em combate
            "4", "1",             // usar a Espada Curta: não é usável
            "4", "99",            // posição inexistente
            "4", "4294967298",    // número enorme não pode "dar a volta" e virar a posição 2
            "5", "2",             // equipar uma poção
            "0", "0");

        assertTrue(saida.contains("⚠ Opção inválida: digite um número de 0 a 5."));
        assertTrue(saida.contains("⚠ Classe inválida: 7. Use GUERREIRO ou MAGO."));
        assertTrue(saida.contains("Partida #1 criada. Boa sorte, Kael!"));
        assertTrue(saida.contains("⚠ Opção inválida: digite um dos números mostrados (0 a 10)."));
        assertTrue(saida.contains("⚠ Indisponível em combate: derrote Goblin Batedor primeiro."));
        assertTrue(saida.contains("⚠ Não é possível usar Espada Curta diretamente."));
        assertTrue(saida.contains("⚠ Não existe item na posição 99."));
        assertTrue(saida.contains("⚠ Não existe item na posição 4294967298."));
        assertEquals(2, jogoService.buscar(1).getHeroi().getPocoes().size());
        assertTrue(saida.contains("⚠ Poção de Cura não é uma arma."));
        assertTrue(console.isEncerradoPeloJogador());
    }

    @Test
    void nomeLongoEAvisadoAntesDeEscolherAClasse() {
        jogar("1", "A".repeat(31), "Kael", "1", "0", "0");

        int aviso = saida.indexOf("⚠ O nome do herói deve ter no máximo 30 caracteres.");
        assertTrue(aviso >= 0);
        assertTrue(aviso < saida.indexOf("Escolha a classe:"));
        assertTrue(saida.contains("Partida #1 criada. Boa sorte, Kael!"));
    }

    @Test
    void consultaDePersonagens() {
        jogoService.criarPartida("Ana", ClassePersonagem.MAGO);
        jogoService.criarPartida("Bruno", ClassePersonagem.GUERREIRO);

        jogar("3",
            "1",            // todos
            "2", "mago",    // filtro por classe
            "2", "",        // Enter volta sem filtrar
            "3",            // só vivos
            "4",            // ranking
            "5", "1",       // detalhes
            "5", "99",      // personagem inexistente
            "0", "0");

        assertTrue(saida.contains("#1 Ana — Mago — vida 85/85 — ouro 0"));
        assertTrue(saida.contains("#2 Bruno — Guerreiro — vida 120/120 — ouro 0"));
        assertTrue(saida.contains("1º #2 Bruno"));
        assertTrue(saida.contains("Mana: 50/50"));
        assertTrue(saida.contains("Cajado de Aprendiz (arma, +2 de dano)  [equipada]"));
        assertTrue(saida.contains("⚠ Personagem 99 não encontrado."));
    }

    @Test
    void mapaMostraAArvoreDeDecisao() {
        jogar("4", "0");

        assertTrue(saida.contains("Floresta Sombria [Goblin Batedor, Goblin da Floresta]"));
        assertTrue(saida.contains("├── esquerda: \"Seguir a trilha do rio\" → Pântano Nebuloso"));
        assertTrue(saida.contains("└── direita: \"Descer aos túneis\" → Mina Abandonada (FINAL)"));
        assertTrue(saida.contains("Altura: 3 | Cenários: 7 | Finais: Cripta Esquecida, Torre do Feiticeiro, "
            + "Covil do Dragão, Mina Abandonada"));
    }

    @Test
    void mapaDaPartidaMarcaAPosicaoAtual() {
        jogar("1", "Kael", "1", "10", "0", "0");

        assertTrue(saida.contains("Floresta Sombria  <== você está aqui"));
        assertTrue(saida.contains("Caminho percorrido: Floresta Sombria"));
    }

    @Test
    void continuaPartidaCriadaForaDoTerminal() {
        // Simula uma partida criada pela API REST (mesmo serviço, mesma memória)
        jogoService.criarPartida("Bruno", null);

        jogar("2", "99", "2", "1", "1", "0", "0");

        assertTrue(saida.contains("⚠ Partida 99 não encontrada."));
        assertTrue(saida.contains("#1  Bruno (Guerreiro) — Floresta Sombria"));
        assertTrue(saida.contains("Bruno golpeou Goblin Batedor"));
    }

    @Test
    void vitoriaMostraOFinalEOResumo() {
        long id = jogoService.criarPartida("Kael", ClassePersonagem.GUERREIRO).getId();
        jogarPeloServicoAteOUltimoGolpe(id);

        jogar("2", String.valueOf(id), "1", "", "0");

        assertEquals(SituacaoPartida.VITORIA, jogoService.buscar(id).getSituacao());
        assertTrue(saida.contains("=== VITÓRIA ==="));
        assertTrue(saida.contains("Final: O Coração da Montanha"));
        assertTrue(saida.contains("VITÓRIA! A maldição de Pedravale foi quebrada."));
        assertTrue(saida.contains("Caminho percorrido: Floresta Sombria → Caverna de Cristal → Mina Abandonada"));
        assertTrue(saida.contains("[x] O Coração da Montanha"));
        assertTrue(saida.contains("Missões concluídas: 3/3 do caminho percorrido"));
    }

    @Test
    void fimDaEntradaSaiSemEncerrarAAplicacao() {
        jogar("1", "Kael");

        assertTrue(saida.contains("Fim da entrada: saindo do modo terminal."));
        assertFalse(console.isEncerradoPeloJogador());
    }

    @Test
    void barraDeVidaProporcional() {
        assertEquals("[##########----------] 60/120", TelaJogo.barra(60, 120));
        assertEquals("[#-------------------] 1/120", TelaJogo.barra(1, 120));
        assertEquals("[--------------------] 0/50", TelaJogo.barra(0, 50));
    }

    // Vai sempre à direita (Caverna -> Mina) e para com o Troll Rei a um golpe da derrota
    private void jogarPeloServicoAteOUltimoGolpe(long id) {
        while (true) {
            Partida partida = jogoService.buscar(id);
            Personagem heroi = partida.getHeroi();
            Inimigo inimigo = partida.getInimigoAtual();
            if (inimigo == null) {
                if (!partida.isDescansouNoCenario()) {
                    jogoService.descansar(id);
                }
                jogoService.avancar(id, Direcao.DIREITA);
                continue;
            }
            int dano = Guerreiro.DANO_BASE + heroi.getArmaEquipada().getBonusDano();
            boolean chefeFinal = partida.getCenarioAtual().isFinalDaAventura()
                && inimigo.equals(partida.getCenarioAtual().getChefe());
            if (chefeFinal && inimigo.getVida() <= dano) {
                return;
            }
            if (heroi.getVida() < 40 && !heroi.getPocoes().isEmpty()) {
                jogoService.curar(id);
            } else {
                jogoService.atacar(id);
            }
        }
    }
}
