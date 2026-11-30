package lp2.aventura.spring.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import lp2.aventura.spring.arvore.ArvoreBinaria;
import lp2.aventura.spring.arvore.Direcao;
import lp2.aventura.spring.arvore.NoArvore;
import lp2.aventura.spring.exception.CaminhoInvalidoException;
import lp2.aventura.spring.model.cenario.Cenario;
import lp2.aventura.spring.model.inimigo.Esqueleto;
import lp2.aventura.spring.model.inimigo.Inimigo;
import lp2.aventura.spring.model.inimigo.Lobo;
import lp2.aventura.spring.model.item.Pocao;
import lp2.aventura.spring.model.missao.Missao;
import lp2.aventura.spring.model.personagem.Guerreiro;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Partida e Cenário")
class PartidaTest {
    private Inimigo lobo;
    private Inimigo guardiao;
    private Inimigo rei;
    private Partida partida;

    // Mapa pequeno: Floresta -> (esq) Cripta | (dir) sem caminho
    @BeforeEach
    void preparar() {
        lobo = new Lobo("Lobo Cinzento", 20, 4);
        guardiao = new Esqueleto("Guardião", 10, 3);
        rei = new Esqueleto("Rei", 30, 5);
        ArvoreBinaria<Cenario> mapa = new ArvoreBinaria<>();
        NoArvore<Cenario> floresta = mapa.definirRaiz(new Cenario("Floresta", "Árvores.", List.of(lobo), false));
        mapa.inserirEsquerda(floresta, "Explorar as ruínas",
            new Cenario("Cripta", "Ossos.", List.of(guardiao, rei), true));
        Missao missao = new Missao("Ossos Inquietos", "Derrote o Rei", rei, new Pocao("Poção de Cura", 20, 30), 50);
        partida = new Partida(7, new Guerreiro(1, "Kael"), mapa, List.of(missao));
    }

    @Test
    @DisplayName("começa na raiz, em andamento e com a raiz no caminho percorrido")
    void estadoInicial() {
        assertThat(partida.getId()).isEqualTo(7);
        assertThat(partida.getCenarioAtual().getNome()).isEqualTo("Floresta");
        assertThat(partida.getInimigoAtual()).isEqualTo(lobo);
        assertThat(partida.getCaminhoPercorrido()).containsExactly("Floresta");
        assertThat(partida.getSituacao()).isEqualTo(SituacaoPartida.EM_ANDAMENTO);
        assertThat(partida.isEncerrada()).isFalse();
    }

    @Test
    @DisplayName("opções de caminho mostram só os filhos existentes")
    void opcoesDeCaminho() {
        assertThat(partida.getOpcoesDeCaminho())
            .containsOnlyKeys("esquerda")
            .containsEntry("esquerda", "Explorar as ruínas → Cripta");
    }

    @Test
    @DisplayName("avançar move o herói, registra o caminho e libera um novo descanso")
    void avancar() {
        partida.marcarDescanso();

        partida.avancar(Direcao.ESQUERDA);

        assertThat(partida.getCenarioAtual().getNome()).isEqualTo("Cripta");
        assertThat(partida.getCaminhoPercorrido()).containsExactly("Floresta", "Cripta");
        assertThat(partida.isDescansouNoCenario()).isFalse();
        assertThat(partida.getOpcoesDeCaminho()).isEmpty();
    }

    @Test
    @DisplayName("avançar para um lado sem caminho lança CaminhoInvalidoException")
    void avancarSemCaminho() {
        assertThatThrownBy(() -> partida.avancar(Direcao.DIREITA))
            .isInstanceOf(CaminhoInvalidoException.class)
            .hasMessage("Não há caminho à direita a partir de Floresta.");
        assertThat(partida.getCaminhoPercorrido()).containsExactly("Floresta");
    }

    @Test
    @DisplayName("o cenário passa para o próximo inimigo vivo e fica limpo no fim")
    void cenarioLimpo() {
        partida.avancar(Direcao.ESQUERDA);
        Cenario cripta = partida.getCenarioAtual();

        assertThat(cripta.getChefe()).isEqualTo(rei);
        guardiao.receberDano(100);
        assertThat(cripta.getInimigoAtual()).isEqualTo(rei);
        assertThat(cripta.getInimigosVivos()).containsExactly(rei);
        rei.receberDano(100);

        assertThat(cripta.isLimpo()).isTrue();
        assertThat(cripta.getInimigoAtual()).isNull();
        assertThat(partida.getInimigosDerrotados()).isEqualTo(2);
    }

    @Test
    @DisplayName("missaoDe encontra a missão do inimigo (ou null)")
    void missaoDoInimigo() {
        assertThat(partida.missaoDe(rei).getTitulo()).isEqualTo("Ossos Inquietos");
        assertThat(partida.missaoDe(lobo)).isNull();
    }

    @Test
    @DisplayName("listas expostas são cópias (encapsulamento)")
    void listasSaoCopias() {
        partida.getCaminhoPercorrido().add("Lugar Falso");
        partida.getMissoes().clear();
        partida.registrarEventos(List.of("Evento"));
        partida.getUltimosEventos().clear();

        assertThat(partida.getCaminhoPercorrido()).containsExactly("Floresta");
        assertThat(partida.getMissoes()).hasSize(1);
        assertThat(partida.getUltimosEventos()).containsExactly("Evento");
    }

    @Test
    @DisplayName("vencer e perder encerram a partida")
    void encerrar() {
        partida.vencer();
        assertThat(partida.getSituacao()).isEqualTo(SituacaoPartida.VITORIA);
        assertThat(partida.isEncerrada()).isTrue();

        partida.perder();
        assertThat(partida.getSituacao()).isEqualTo(SituacaoPartida.DERROTA);
    }

    @Test
    @DisplayName("concluir a missão dá ouro e itens só uma vez")
    void concluirMissao() {
        Missao missao = partida.missaoDe(rei);
        Guerreiro heroi = (Guerreiro) partida.getHeroi();

        List<String> eventos = missao.concluir(heroi);
        List<String> denovo = missao.concluir(heroi);

        assertThat(eventos).containsExactly("Missão concluída: Ossos Inquietos", "Recompensa: 50 moedas e Poção de Cura");
        assertThat(denovo).isEmpty();
        assertThat(missao.isConcluida()).isTrue();
        assertThat(heroi.getOuro()).isEqualTo(50);
        assertThat(heroi.getPocoes()).hasSize(1);
    }
}
