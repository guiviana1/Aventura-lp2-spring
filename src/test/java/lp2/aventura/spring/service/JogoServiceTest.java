package lp2.aventura.spring.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import lp2.aventura.spring.arvore.Direcao;
import lp2.aventura.spring.exception.AcaoInvalidaException;
import lp2.aventura.spring.exception.CaminhoInvalidoException;
import lp2.aventura.spring.exception.ItemIndisponivelException;
import lp2.aventura.spring.exception.ItemNaoUsavelException;
import lp2.aventura.spring.exception.PartidaEncerradaException;
import lp2.aventura.spring.exception.PartidaNaoEncontradaException;
import lp2.aventura.spring.exception.VidaInsuficienteException;
import lp2.aventura.spring.model.Partida;
import lp2.aventura.spring.model.SituacaoPartida;
import lp2.aventura.spring.model.inimigo.Inimigo;
import lp2.aventura.spring.model.item.Arma;
import lp2.aventura.spring.model.item.Item;
import lp2.aventura.spring.model.item.Reliquia;
import lp2.aventura.spring.model.missao.Missao;
import lp2.aventura.spring.model.personagem.ClassePersonagem;
import lp2.aventura.spring.model.personagem.Mago;
import lp2.aventura.spring.model.personagem.Personagem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

// Serviços montados à mão (sem Spring) e Random fixo: os Goblins nunca atacam duas vezes
@DisplayName("JogoService")
class JogoServiceTest {
    private PersonagemService personagemService;
    private JogoService jogoService;

    @BeforeEach
    void preparar() {
        MapaService mapaService = new MapaService(RandomFixo.semAtaqueDuplo());
        MissaoService missaoService = new MissaoService();
        personagemService = new PersonagemService();
        BatalhaService batalhaService = new BatalhaService(missaoService, mapaService);
        jogoService = new JogoService(personagemService, missaoService, batalhaService, mapaService);
    }

    private Partida novaPartida() {
        return jogoService.criarPartida("Kael", ClassePersonagem.GUERREIRO);
    }

    // Ataca até não sobrar inimigo no cenário atual
    private void limparCenario(Partida partida) {
        int limite = 50;
        while (partida.getInimigoAtual() != null && !partida.isEncerrada() && limite-- > 0) {
            jogoService.atacar(partida.getId());
        }
        assertThat(partida.getCenarioAtual().isLimpo()).isTrue();
    }

    // Dá ao herói uma arma lendária para testar o fluxo sem depender do equilíbrio do combate
    private void equiparArmaLendaria(Partida partida) {
        Personagem heroi = partida.getHeroi();
        heroi.adicionarItem(new Arma("Lâmina Lendária", 0, 200));
        jogoService.equipar(partida.getId(), heroi.getItens().size());
    }

    @Nested
    @DisplayName("Criação e consulta de partidas")
    class Criacao {

        @Test
        @DisplayName("cria a partida na Floresta Sombria com o primeiro inimigo à vista")
        void criarPartida() {
            Partida partida = novaPartida();

            assertThat(partida.getSituacao()).isEqualTo(SituacaoPartida.EM_ANDAMENTO);
            assertThat(partida.getCenarioAtual().getNome()).isEqualTo(MapaService.FLORESTA);
            assertThat(partida.getCaminhoPercorrido()).containsExactly(MapaService.FLORESTA);
            assertThat(partida.getInimigoAtual().getNome()).isEqualTo("Goblin Batedor");
            assertThat(partida.getMissoes()).hasSize(7).noneMatch(Missao::isConcluida);
            assertThat(partida.getOpcoesDeCaminho()).containsOnlyKeys("esquerda", "direita");
            assertThat(partida.getUltimosEventos())
                .startsWith("=== AVENTURA SOLO ===")
                .contains("Kael, o Guerreiro, parte da vila para encontrar a origem do mal e destruí-la.",
                    "--- Floresta Sombria ---", "Você encontrou: Goblin Batedor");
        }

        @Test
        @DisplayName("sem nome e sem classe usa Kael, o Guerreiro")
        void valoresPadrao() {
            Partida partida = jogoService.criarPartida("  ", null);

            assertThat(partida.getHeroi().getNome()).isEqualTo(JogoService.NOME_PADRAO);
            assertThat(partida.getHeroi().getClasse()).isEqualTo(ClassePersonagem.GUERREIRO);
        }

        @Test
        @DisplayName("o herói da partida também fica cadastrado no PersonagemService")
        void heroiCadastrado() {
            Partida partida = jogoService.criarPartida("Lyra", ClassePersonagem.MAGO);

            assertThat(partida.getHeroi()).isInstanceOf(Mago.class);
            assertThat(personagemService.buscar(partida.getHeroi().getId())).isSameAs(partida.getHeroi());
        }

        @Test
        @DisplayName("buscar partida inexistente lança PartidaNaoEncontradaException")
        void partidaInexistente() {
            assertThatThrownBy(() -> jogoService.buscar(42))
                .isInstanceOf(PartidaNaoEncontradaException.class)
                .hasMessage("Partida 42 não encontrada.");
            assertThatThrownBy(() -> jogoService.atacar(42)).isInstanceOf(PartidaNaoEncontradaException.class);
        }

        @Test
        @DisplayName("lista as partidas em ordem de id e filtra pela situação")
        void listarPartidas() {
            Partida primeira = novaPartida();
            Partida segunda = novaPartida();
            Partida terceira = novaPartida();
            segunda.perder();

            assertThat(jogoService.listarPartidas()).containsExactly(primeira, segunda, terceira);
            assertThat(jogoService.listarPartidas(SituacaoPartida.EM_ANDAMENTO)).containsExactly(primeira, terceira);
            assertThat(jogoService.listarPartidas(SituacaoPartida.DERROTA)).containsExactly(segunda);
            assertThat(jogoService.listarPartidas(SituacaoPartida.VITORIA)).isEmpty();
        }
    }

    @Nested
    @DisplayName("Ataques")
    class Ataques {

        @Test
        @DisplayName("o herói ataca e o inimigo revida")
        void atacar() {
            Partida partida = novaPartida();
            Inimigo goblin = partida.getInimigoAtual();

            jogoService.atacar(partida.getId());

            assertThat(goblin.getVida()).isEqualTo(25 - 15);
            assertThat(partida.getHeroi().getVida()).isEqualTo(120 - 5);
            assertThat(partida.getUltimosEventos()).containsExactly(
                "Kael golpeou Goblin Batedor com Espada Curta. Dano causado: 15",
                "Goblin Batedor atacou Kael. Dano recebido: 5",
                "Vida de Kael: 115/120",
                "Vida de Goblin Batedor: 10/25");
        }

        @Test
        @DisplayName("ao derrotar um inimigo, surge o próximo do cenário")
        void derrotarInimigo() {
            Partida partida = novaPartida();

            jogoService.atacar(partida.getId());
            jogoService.atacar(partida.getId());

            assertThat(partida.getUltimosEventos()).contains("Goblin Batedor foi derrotado.", "Surge: Goblin da Floresta");
            assertThat(partida.getInimigoAtual().getNome()).isEqualTo("Goblin da Floresta");
            assertThat(partida.getInimigosDerrotados()).isEqualTo(1);
        }

        @Test
        @DisplayName("limpar o cenário conclui a missão, dá a recompensa e mostra os caminhos")
        void limparCenarioConcluiMissao() {
            Partida partida = novaPartida();

            limparCenario(partida);

            Missao missao = partida.getMissoes().get(0);
            assertThat(missao.isConcluida()).isTrue();
            assertThat(partida.getHeroi().getOuro()).isEqualTo(20);
            assertThat(partida.getHeroi().getPocoes()).hasSize(3);
            assertThat(partida.getInimigosDerrotados()).isEqualTo(2);
            assertThat(partida.getUltimosEventos()).contains(
                "Missão concluída: Problemas na Floresta",
                "Floresta Sombria está livre! Escolha seu caminho:",
                "esquerda: Seguir a trilha do rio → Pântano Nebuloso",
                "direita: Subir a encosta rochosa → Caverna de Cristal");
        }

        @Test
        @DisplayName("atacar sem inimigos lança AcaoInvalidaException")
        void atacarSemInimigo() {
            Partida partida = novaPartida();
            limparCenario(partida);

            assertThatThrownBy(() -> jogoService.atacar(partida.getId()))
                .isInstanceOf(AcaoInvalidaException.class)
                .hasMessage("Não há inimigos aqui. Avance pelo caminho.");
            assertThatThrownBy(() -> jogoService.usarHabilidade(partida.getId()))
                .isInstanceOf(AcaoInvalidaException.class);
        }

        @Test
        @DisplayName("Golpe Furioso custa vida e um golpe fatal não sofre revide")
        void golpeFurioso() {
            Partida partida = novaPartida();

            jogoService.usarHabilidade(partida.getId());

            assertThat(partida.getHeroi().getVida()).isEqualTo(120 - 15);
            assertThat(partida.getUltimosEventos()).contains(
                "Kael desfere Golpe Furioso em Goblin Batedor. Dano causado: 35",
                "Goblin Batedor foi derrotado.");
        }

        @Test
        @DisplayName("Golpe Furioso com pouca vida lança VidaInsuficienteException")
        void golpeFuriosoSemVida() {
            Partida partida = novaPartida();
            partida.getHeroi().receberDano(110);

            assertThatThrownBy(() -> jogoService.usarHabilidade(partida.getId()))
                .isInstanceOf(VidaInsuficienteException.class);
            assertThat(partida.getInimigoAtual().getVida()).isEqualTo(25);
        }

        @Test
        @DisplayName("Bola de Fogo do mago gasta mana")
        void bolaDeFogo() {
            Partida partida = jogoService.criarPartida("Lyra", ClassePersonagem.MAGO);
            Mago mago = (Mago) partida.getHeroi();

            jogoService.usarHabilidade(partida.getId());

            assertThat(mago.getMana()).isEqualTo(30);
            assertThat(partida.getUltimosEventos()).contains("Goblin Batedor foi derrotado.");
        }
    }

    @Nested
    @DisplayName("Cura")
    class Cura {

        @Test
        @DisplayName("curar em combate bebe uma poção e o inimigo revida")
        void curarEmCombate() {
            Partida partida = novaPartida();
            Personagem heroi = partida.getHeroi();
            heroi.receberDano(50);

            jogoService.curar(partida.getId());

            assertThat(heroi.getVida()).isEqualTo(70 + 30 - 5);
            assertThat(heroi.getPocoes()).hasSize(1);
            assertThat(partida.getUltimosEventos()).startsWith("Kael usou Poção de Cura e recuperou 30 de vida (100/120).")
                .contains("Goblin Batedor atacou Kael. Dano recebido: 5");
        }

        @Test
        @DisplayName("curar fora de combate não provoca revide")
        void curarSemInimigo() {
            Partida partida = novaPartida();
            limparCenario(partida);
            Personagem heroi = partida.getHeroi();
            heroi.receberDano(60);
            int vidaAntes = heroi.getVida();

            jogoService.curar(partida.getId());

            assertThat(heroi.getVida()).isEqualTo(vidaAntes + 30);
            assertThat(partida.getUltimosEventos()).hasSize(1);
        }

        @Test
        @DisplayName("curar com a vida cheia é recusado e a poção não é gasta")
        void curarComVidaCheia() {
            Partida partida = novaPartida();

            assertThatThrownBy(() -> jogoService.curar(partida.getId()))
                .isInstanceOf(AcaoInvalidaException.class)
                .hasMessage("Kael já está com a vida cheia.");
            assertThat(partida.getHeroi().getPocoes()).hasSize(2);
        }

        @Test
        @DisplayName("sem poções lança ItemIndisponivelException")
        void curarSemPocao() {
            Partida partida = novaPartida();
            limparCenario(partida);
            partida.getHeroi().receberDano(100);
            jogoService.curar(partida.getId());
            jogoService.curar(partida.getId());
            jogoService.curar(partida.getId());

            assertThatThrownBy(() -> jogoService.curar(partida.getId()))
                .isInstanceOf(ItemIndisponivelException.class)
                .hasMessage("Nenhuma poção disponível no inventário.");
        }

        @Test
        @DisplayName("usar item pela posição: poção cura, arma não é usável e posição vazia falha")
        void usarItem() {
            Partida partida = novaPartida();
            partida.getHeroi().receberDano(40);

            jogoService.usarItem(partida.getId(), 2);

            assertThat(partida.getHeroi().getVida()).isEqualTo(80 + 30 - 5);
            assertThatThrownBy(() -> jogoService.usarItem(partida.getId(), 1)).isInstanceOf(ItemNaoUsavelException.class);
            assertThatThrownBy(() -> jogoService.usarItem(partida.getId(), 9)).isInstanceOf(ItemIndisponivelException.class);
        }

        @Test
        @DisplayName("equipar não gasta o turno: o inimigo não revida")
        void equiparSemRevide() {
            Partida partida = novaPartida();

            jogoService.equipar(partida.getId(), 1);

            assertThat(partida.getHeroi().getVida()).isEqualTo(120);
            assertThat(partida.getUltimosEventos()).containsExactly("Kael já está usando Espada Curta.");
            assertThatThrownBy(() -> jogoService.equipar(partida.getId(), 2)).isInstanceOf(ItemNaoUsavelException.class);
        }
    }

    @Nested
    @DisplayName("Descanso")
    class Descanso {

        @Test
        @DisplayName("não dá para descansar com inimigos por perto")
        void descansarEmCombate() {
            Partida partida = novaPartida();

            assertThatThrownBy(() -> jogoService.descansar(partida.getId()))
                .isInstanceOf(AcaoInvalidaException.class)
                .hasMessage("Não é possível descansar com inimigos por perto.");
        }

        @Test
        @DisplayName("descansar recupera até 30 de vida, uma vez por cenário")
        void descansarUmaVez() {
            Partida partida = novaPartida();
            limparCenario(partida);
            Personagem heroi = partida.getHeroi();
            heroi.receberDano(60);
            int vidaAntes = heroi.getVida();

            jogoService.descansar(partida.getId());

            assertThat(heroi.getVida()).isEqualTo(vidaAntes + JogoService.CURA_DESCANSO);
            assertThat(partida.isDescansouNoCenario()).isTrue();
            assertThatThrownBy(() -> jogoService.descansar(partida.getId()))
                .isInstanceOf(AcaoInvalidaException.class)
                .hasMessageContaining("já descansou");
        }

        @Test
        @DisplayName("com a vida cheia o descanso é permitido e recupera 0")
        void descansarComVidaCheia() {
            Partida partida = novaPartida();
            limparCenario(partida);
            partida.getHeroi().curar(1000);

            jogoService.descansar(partida.getId());

            assertThat(partida.getHeroi().getVida()).isEqualTo(120);
            assertThat(partida.getUltimosEventos())
                .containsExactly("Kael acende uma fogueira e descansa. A vida já estava cheia (120/120).");
        }

        @Test
        @DisplayName("o mago também recupera 20 de mana ao descansar")
        void magoRecuperaMana() {
            Partida partida = jogoService.criarPartida("Lyra", ClassePersonagem.MAGO);
            Mago mago = (Mago) partida.getHeroi();
            // Duas Bolas de Fogo derrubam os dois goblins (mana 50 -> 10)
            jogoService.usarHabilidade(partida.getId());
            jogoService.usarHabilidade(partida.getId());
            assertThat(partida.getCenarioAtual().isLimpo()).isTrue();

            jogoService.descansar(partida.getId());

            assertThat(mago.getMana()).isEqualTo(10 + Mago.MANA_DESCANSO);
            assertThat(partida.getUltimosEventos()).contains("Recuperou 20 de mana (30/50).");
        }

        @Test
        @DisplayName("com a mana cheia o descanso não fala de mana")
        void magoComManaCheiaNaoMostraMana() {
            Partida partida = jogoService.criarPartida("Lyra", ClassePersonagem.MAGO);
            partida.getCenarioAtual().getInimigos().forEach(inimigo -> inimigo.receberDano(1000));

            jogoService.descansar(partida.getId());

            assertThat(partida.getUltimosEventos())
                .containsExactly("Lyra acende uma fogueira e descansa. A vida já estava cheia (85/85).");
        }

        @Test
        @DisplayName("ao avançar para outro cenário, o descanso fica liberado de novo")
        void descansoLiberadoAoAvancar() {
            Partida partida = novaPartida();
            limparCenario(partida);
            jogoService.descansar(partida.getId());

            jogoService.avancar(partida.getId(), Direcao.ESQUERDA);
            limparCenario(partida);
            jogoService.descansar(partida.getId());

            assertThat(partida.isDescansouNoCenario()).isTrue();
        }
    }

    @Nested
    @DisplayName("Movimentação pela árvore de decisão")
    class Movimentacao {

        @Test
        @DisplayName("missões dos outros ramos ficam fora do caminho")
        void missoesDoCaminho() {
            Partida partida = novaPartida();
            limparCenario(partida);
            jogoService.avancar(partida.getId(), Direcao.DIREITA);

            List<String> doCaminho = partida.getMissoesDoCaminho().stream().map(Missao::getTitulo).toList();
            List<String> outroCaminho = partida.getMissoes().stream()
                .filter(partida::isMissaoDeOutroCaminho)
                .map(Missao::getTitulo)
                .toList();

            assertThat(doCaminho).containsExactly("Problemas na Floresta", "O Gigante de Cristal");
            assertThat(outroCaminho).containsExactly("Uivos na Névoa", "Ossos Inquietos", "A Queda do Lich");
            assertThat(partida.cenarioDa(partida.getMissoes().get(0)).getNome()).isEqualTo(MapaService.FLORESTA);
        }

        @Test
        @DisplayName("avançar à esquerda leva ao Pântano Nebuloso")
        void avancarEsquerda() {
            Partida partida = novaPartida();
            limparCenario(partida);

            jogoService.avancar(partida.getId(), Direcao.ESQUERDA);

            assertThat(partida.getCenarioAtual().getNome()).isEqualTo(MapaService.PANTANO);
            assertThat(partida.getCaminhoPercorrido()).containsExactly(MapaService.FLORESTA, MapaService.PANTANO);
            assertThat(partida.getInimigoAtual().getNome()).isEqualTo("Lobo do Pântano");
            assertThat(partida.getUltimosEventos()).startsWith(
                "Kael decide: Seguir a trilha do rio.", "--- Pântano Nebuloso ---")
                .endsWith("Você encontrou: Lobo do Pântano");
        }

        @Test
        @DisplayName("avançar à direita leva à Caverna de Cristal")
        void avancarDireita() {
            Partida partida = novaPartida();
            limparCenario(partida);

            jogoService.avancar(partida.getId(), Direcao.DIREITA);

            assertThat(partida.getCenarioAtual().getNome()).isEqualTo(MapaService.CAVERNA);
            assertThat(partida.getCaminhoPercorrido()).containsExactly(MapaService.FLORESTA, MapaService.CAVERNA);
            assertThat(partida.getInimigoAtual().getNome()).isEqualTo("Troll da Caverna");
            assertThat(partida.getOpcoesDeCaminho()).containsEntry("esquerda", "Seguir o calor → Covil do Dragão");
        }

        @Test
        @DisplayName("avançar com inimigos vivos lança AcaoInvalidaException")
        void avancarComInimigos() {
            Partida partida = novaPartida();

            assertThatThrownBy(() -> jogoService.avancar(partida.getId(), Direcao.ESQUERDA))
                .isInstanceOf(AcaoInvalidaException.class)
                .hasMessage("Derrote Goblin Batedor antes de avançar.");
            assertThat(partida.getCaminhoPercorrido()).containsExactly(MapaService.FLORESTA);
        }

        @Test
        @DisplayName("avançar com menos de 20 de vida lança VidaInsuficienteException; curado, segue viagem")
        void avancarSemVida() {
            Partida partida = novaPartida();
            limparCenario(partida);
            Personagem heroi = partida.getHeroi();
            heroi.receberDano(heroi.getVida() - 19);

            assertThatThrownBy(() -> jogoService.avancar(partida.getId(), Direcao.DIREITA))
                .isInstanceOf(VidaInsuficienteException.class)
                .hasMessageContaining("Vida insuficiente para seguir viagem (19)");
            assertThat(partida.getCenarioAtual().getNome()).isEqualTo(MapaService.FLORESTA);

            jogoService.curar(partida.getId());
            jogoService.avancar(partida.getId(), Direcao.DIREITA);

            assertThat(partida.getCenarioAtual().getNome()).isEqualTo(MapaService.CAVERNA);
        }

        @Test
        @DisplayName("com exatamente 20 de vida já é possível avançar")
        void avancarComVidaMinima() {
            Partida partida = novaPartida();
            limparCenario(partida);
            Personagem heroi = partida.getHeroi();
            heroi.receberDano(heroi.getVida() - JogoService.VIDA_MINIMA_PARA_AVANCAR);

            jogoService.avancar(partida.getId(), Direcao.ESQUERDA);

            assertThat(partida.getCenarioAtual().getNome()).isEqualTo(MapaService.PANTANO);
        }

        @Test
        @DisplayName("num cenário final não há para onde avançar (CaminhoInvalidoException)")
        void avancarDoFinal() {
            Partida partida = novaPartida();
            equiparArmaLendaria(partida);
            limparCenario(partida);
            jogoService.avancar(partida.getId(), Direcao.ESQUERDA);
            limparCenario(partida);
            jogoService.avancar(partida.getId(), Direcao.ESQUERDA);

            assertThat(partida.getCenarioAtual().isFinalDaAventura()).isTrue();
            assertThat(partida.getOpcoesDeCaminho()).isEmpty();
            assertThat(partida.getUltimosEventos())
                .contains("Este é o fim da jornada: derrote Rei Esqueleto para quebrar a maldição.");
            assertThatThrownBy(() -> jogoService.avancar(partida.getId(), Direcao.DIREITA))
                .isInstanceOf(CaminhoInvalidoException.class)
                .hasMessageContaining("fim da jornada");
        }

        @Test
        @DisplayName("a recompensa de arma do Pântano pode ser equipada")
        void equiparRecompensa() {
            Partida partida = novaPartida();
            limparCenario(partida);
            jogoService.avancar(partida.getId(), Direcao.ESQUERDA);
            limparCenario(partida);
            List<Item> itens = partida.getHeroi().getItens();
            int posicao = itens.indexOf(new Arma("Espada de Ferro", 0, 0)) + 1;

            jogoService.equipar(partida.getId(), posicao);

            assertThat(posicao).isPositive();
            assertThat(partida.getHeroi().getArmaEquipada().getBonusDano()).isEqualTo(6);
        }
    }

    @Nested
    @DisplayName("Fim de jogo")
    class FimDeJogo {

        @ParameterizedTest(name = "{0} + {1} → {2}")
        @CsvSource({
            "ESQUERDA, ESQUERDA, Cripta Esquecida, Final: O Descanso dos Reis",
            "ESQUERDA, DIREITA, Torre do Feiticeiro, Final: As Estrelas Voltam",
            "DIREITA, ESQUERDA, Covil do Dragão, Final: O Matador de Dragões",
            "DIREITA, DIREITA, Mina Abandonada, Final: O Coração da Montanha"})
        @DisplayName("percorrer um caminho inteiro até o final leva à vitória")
        void caminhoCompletoAteAVitoria(Direcao primeira, Direcao segunda, String cenarioFinal, String titulo) {
            Partida partida = novaPartida();
            equiparArmaLendaria(partida);

            limparCenario(partida);
            jogoService.avancar(partida.getId(), primeira);
            limparCenario(partida);
            jogoService.avancar(partida.getId(), segunda);
            limparCenario(partida);

            assertThat(partida.getSituacao()).isEqualTo(SituacaoPartida.VITORIA);
            assertThat(partida.getCaminhoPercorrido()).hasSize(3).endsWith(cenarioFinal);
            assertThat(partida.getUltimosEventos())
                .contains("=== VITÓRIA ===", titulo)
                .endsWith("AVENTURA CONCLUÍDA! Parabéns, aventureiro!");
            assertThat(partida.getMissoes()).filteredOn(Missao::isConcluida).hasSize(3);
            assertThat(partida.getHeroi().itensDoTipo(Reliquia.class)).hasSize(1);
            assertThat(jogoService.listarPartidas(SituacaoPartida.VITORIA)).containsExactly(partida);
        }

        @Test
        @DisplayName("depois da vitória nenhuma ação é aceita")
        void acaoDepoisDaVitoria() {
            Partida partida = novaPartida();
            equiparArmaLendaria(partida);
            limparCenario(partida);
            jogoService.avancar(partida.getId(), Direcao.DIREITA);
            limparCenario(partida);
            jogoService.avancar(partida.getId(), Direcao.ESQUERDA);
            limparCenario(partida);

            assertThatThrownBy(() -> jogoService.descansar(partida.getId()))
                .isInstanceOf(PartidaEncerradaException.class);
            assertThatThrownBy(() -> jogoService.avancar(partida.getId(), Direcao.ESQUERDA))
                .isInstanceOf(PartidaEncerradaException.class);
        }

        @Test
        @DisplayName("se o herói morre a partida termina em derrota")
        void derrota() {
            Partida partida = novaPartida();
            Personagem heroi = partida.getHeroi();
            heroi.receberDano(heroi.getVida() - 1);

            jogoService.atacar(partida.getId());

            assertThat(heroi.isVivo()).isFalse();
            assertThat(partida.getSituacao()).isEqualTo(SituacaoPartida.DERROTA);
            assertThat(partida.getUltimosEventos())
                .endsWith("Kael foi derrotado. Fim da aventura.", "=== FIM DE JOGO ===");
            assertThat(jogoService.listarPartidas(SituacaoPartida.DERROTA)).containsExactly(partida);
        }

        @Test
        @DisplayName("depois da derrota toda ação lança PartidaEncerradaException")
        void acaoDepoisDaDerrota() {
            Partida partida = novaPartida();
            Personagem heroi = partida.getHeroi();
            heroi.receberDano(heroi.getVida() - 1);
            jogoService.atacar(partida.getId());
            long id = partida.getId();

            assertThatThrownBy(() -> jogoService.atacar(id))
                .isInstanceOf(PartidaEncerradaException.class)
                .hasMessage("A partida " + id + " já foi encerrada (DERROTA).");
            assertThatThrownBy(() -> jogoService.usarHabilidade(id)).isInstanceOf(PartidaEncerradaException.class);
            assertThatThrownBy(() -> jogoService.curar(id)).isInstanceOf(PartidaEncerradaException.class);
            assertThatThrownBy(() -> jogoService.descansar(id)).isInstanceOf(PartidaEncerradaException.class);
            assertThatThrownBy(() -> jogoService.usarItem(id, 2)).isInstanceOf(PartidaEncerradaException.class);
            assertThatThrownBy(() -> jogoService.equipar(id, 1)).isInstanceOf(PartidaEncerradaException.class);
            assertThatThrownBy(() -> jogoService.avancar(id, Direcao.ESQUERDA))
                .isInstanceOf(PartidaEncerradaException.class);
        }

        @Test
        @DisplayName("uma partida jogada só com ataques e poções sempre termina (vitória ou derrota)")
        void partidaSempreTermina() {
            Partida partida = novaPartida();
            int turnos = 0;
            while (!partida.isEncerrada() && turnos++ < 500) {
                Personagem heroi = partida.getHeroi();
                if (partida.getInimigoAtual() == null) {
                    if (!partida.isDescansouNoCenario()) {
                        jogoService.descansar(partida.getId());
                    }
                    if (heroi.getVida() < JogoService.VIDA_MINIMA_PARA_AVANCAR) {
                        jogoService.curar(partida.getId());
                    }
                    jogoService.avancar(partida.getId(), Direcao.DIREITA);
                } else if (heroi.getVida() < 40 && !heroi.getPocoes().isEmpty()) {
                    jogoService.curar(partida.getId());
                } else {
                    jogoService.atacar(partida.getId());
                }
            }

            assertThat(partida.isEncerrada()).isTrue();
            assertThat(partida.getSituacao()).isIn(SituacaoPartida.VITORIA, SituacaoPartida.DERROTA);
        }
    }
}
