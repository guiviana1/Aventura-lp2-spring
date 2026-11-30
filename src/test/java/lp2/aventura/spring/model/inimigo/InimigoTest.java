package lp2.aventura.spring.model.inimigo;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Random;
import lp2.aventura.spring.model.personagem.Guerreiro;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("Inimigos")
class InimigoTest {
    private Guerreiro heroi;

    @BeforeEach
    void preparar() {
        heroi = new Guerreiro(1, "Kael");
    }

    // Random com resultado fixo para o teste não depender da sorte
    private static Random sorteioFixo(int valor) {
        return new Random() {
            @Override
            public int nextInt(int limite) {
                return valor;
            }
        };
    }

    private int danoDoAtaque(Inimigo inimigo) {
        int antes = heroi.getVida();
        inimigo.atacar(heroi);
        return antes - heroi.getVida();
    }

    @Nested
    @DisplayName("Goblin")
    class GoblinTest {

        @Test
        @DisplayName("ataca duas vezes quando o sorteio cai nos 30%")
        void ataqueDuplo() {
            Goblin goblin = new Goblin("Goblin Batedor", 25, 5, sorteioFixo(0));

            List<String> eventos = goblin.atacar(heroi);

            assertThat(heroi.getVida()).isEqualTo(120 - 10);
            assertThat(eventos).containsExactly(
                "Goblin Batedor atacou Kael. Dano recebido: 5",
                "Goblin Batedor foi rápido e atacou de novo!",
                "Goblin Batedor atacou Kael. Dano recebido: 5");
        }

        @Test
        @DisplayName("ataca uma vez quando o sorteio falha")
        void ataqueSimples() {
            Goblin goblin = new Goblin("Goblin Batedor", 25, 5, sorteioFixo(30));

            List<String> eventos = goblin.atacar(heroi);

            assertThat(heroi.getVida()).isEqualTo(115);
            assertThat(eventos).hasSize(1);
        }

        @Test
        @DisplayName("não dá o segundo golpe se o alvo já caiu")
        void naoAtacaAlvoDerrotado() {
            Goblin goblin = new Goblin("Goblin Batedor", 25, 5, sorteioFixo(0));
            heroi.receberDano(117);

            List<String> eventos = goblin.atacar(heroi);

            assertThat(heroi.isVivo()).isFalse();
            assertThat(eventos).hasSize(1);
        }
    }

    @Test
    @DisplayName("Esqueleto: o 3º ataque é um golpe pesado com dano dobrado")
    void esqueletoGolpePesado() {
        Esqueleto esqueleto = new Esqueleto("Rei Esqueleto", 75, 12);

        assertThat(danoDoAtaque(esqueleto)).isEqualTo(12);
        assertThat(danoDoAtaque(esqueleto)).isEqualTo(12);
        List<String> terceiro = esqueleto.atacar(heroi);

        assertThat(terceiro).containsExactly(
            "Rei Esqueleto prepara um golpe pesado!",
            "Rei Esqueleto atacou Kael. Dano recebido: 24");
        assertThat(danoDoAtaque(esqueleto)).isEqualTo(12);
    }

    @Test
    @DisplayName("Lobo: o dano aumenta 2 a cada ataque (fúria)")
    void loboFuria() {
        Lobo lobo = new Lobo("Lobo do Pântano", 40, 7);

        List<String> eventos = lobo.atacar(heroi);

        assertThat(heroi.getVida()).isEqualTo(113);
        assertThat(lobo.getDano()).isEqualTo(9);
        assertThat(eventos).contains("Lobo do Pântano uiva em fúria! Próximo ataque causa 9 de dano.");
        assertThat(danoDoAtaque(lobo)).isEqualTo(9);
        assertThat(danoDoAtaque(lobo)).isEqualTo(11);
    }

    @Nested
    @DisplayName("Troll")
    class TrollTest {

        @Test
        @DisplayName("regenera 5 de vida antes de atacar quando está ferido")
        void regenera() {
            Troll troll = new Troll("Troll da Caverna", 55, 9);
            troll.receberDano(20);

            List<String> eventos = troll.atacar(heroi);

            assertThat(troll.getVida()).isEqualTo(40);
            assertThat(heroi.getVida()).isEqualTo(111);
            assertThat(eventos).containsExactly(
                "Troll da Caverna regenera 5 de vida (40/55).",
                "Troll da Caverna atacou Kael. Dano recebido: 9");
        }

        @Test
        @DisplayName("com vida cheia não regenera")
        void naoRegeneraComVidaCheia() {
            Troll troll = new Troll("Troll da Caverna", 55, 9);

            List<String> eventos = troll.atacar(heroi);

            assertThat(troll.getVida()).isEqualTo(55);
            assertThat(eventos).hasSize(1);
        }

        @Test
        @DisplayName("a regeneração não passa da vida máxima")
        void regeneracaoLimitada() {
            Troll troll = new Troll("Troll da Caverna", 55, 9);
            troll.receberDano(2);

            troll.atacar(heroi);

            assertThat(troll.getVida()).isEqualTo(55);
        }
    }

    @Test
    @DisplayName("Dragão: a cada 2 ataques solta Sopro de Fogo (+10 de dano)")
    void dragaoSoproDeFogo() {
        Dragao dragao = new Dragao("Dragão Ancião", 110, 14);

        assertThat(danoDoAtaque(dragao)).isEqualTo(14);
        List<String> segundo = dragao.atacar(heroi);

        assertThat(segundo).containsExactly(
            "Dragão Ancião enche os pulmões... Sopro de Fogo!",
            "Dragão Ancião atacou Kael. Dano recebido: 24");
        assertThat(heroi.getVida()).isEqualTo(120 - 14 - 24);
        assertThat(danoDoAtaque(dragao)).isEqualTo(14);
    }

    @Test
    @DisplayName("receber dano não deixa a vida negativa e o inimigo morre")
    void inimigoMorre() {
        Lobo lobo = new Lobo("Lobo do Pântano", 40, 7);

        lobo.receberDano(100);

        assertThat(lobo.getVida()).isZero();
        assertThat(lobo.isVivo()).isFalse();
    }

    @Test
    @DisplayName("tipo vem do nome da classe e a igualdade é pelo nome")
    void tipoEIgualdade() {
        assertThat(new Dragao("Dragão Ancião", 110, 14).getTipo()).isEqualTo("dragao");
        assertThat(new Troll("Troll Rei", 85, 11).getTipo()).isEqualTo("troll");
        assertThat(new Lobo("Lobo", 40, 7)).isEqualTo(new Lobo("Lobo", 10, 1));
        assertThat(new Lobo("Lobo", 40, 7)).isNotEqualTo(new Lobo("Outro Lobo", 40, 7));
    }
}
