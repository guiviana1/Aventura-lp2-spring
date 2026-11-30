package lp2.aventura.spring.model.personagem;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import lp2.aventura.spring.exception.ManaInsuficienteException;
import lp2.aventura.spring.model.inimigo.Esqueleto;
import lp2.aventura.spring.model.inimigo.Inimigo;
import lp2.aventura.spring.model.item.Arma;
import lp2.aventura.spring.model.item.Pocao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("Mago")
class MagoTest {
    private Mago mago;
    private Inimigo alvo;

    @BeforeEach
    void preparar() {
        mago = new Mago(2, "Lyra");
        alvo = new Esqueleto("Boneco de Treino", 200, 0);
    }

    private void equipar(Arma arma) {
        mago.adicionarItem(arma);
        mago.equipar(arma);
    }

    @Test
    @DisplayName("começa com 85 de vida e mana cheia (50)")
    void estadoInicial() {
        assertThat(mago.getVida()).isEqualTo(85);
        assertThat(mago.getVidaMaxima()).isEqualTo(Mago.VIDA_MAXIMA);
        assertThat(mago.getMana()).isEqualTo(50);
        assertThat(mago.getManaMaxima()).isEqualTo(Mago.MANA_MAXIMA);
        assertThat(mago.getClasse()).isEqualTo(ClassePersonagem.MAGO);
        assertThat(mago.getNomeHabilidade()).isEqualTo("Bola de Fogo");
    }

    @Nested
    @DisplayName("Ataque normal (Rajada Arcana)")
    class Ataque {

        @Test
        @DisplayName("sem arma causa o dano base (9)")
        void ataqueSemArma() {
            List<String> eventos = mago.atacar(alvo);

            assertThat(alvo.getVida()).isEqualTo(200 - Mago.DANO_BASE);
            assertThat(eventos).containsExactly("Lyra lançou Rajada Arcana em Boneco de Treino. Dano causado: 9");
        }

        @Test
        @DisplayName("aproveita só metade do bônus da arma")
        void ataqueComArma() {
            equipar(new Arma("Cajado Rúnico", 30, 5));

            mago.atacar(alvo);

            // 9 + 5/2 = 9 + 2
            assertThat(alvo.getVida()).isEqualTo(200 - 11);
        }

        @Test
        @DisplayName("ataque normal regenera 5 de mana")
        void ataqueRegeneraMana() {
            mago.usarHabilidade(alvo);

            List<String> eventos = mago.atacar(alvo);

            assertThat(mago.getMana()).isEqualTo(30 + Mago.REGENERACAO_MANA);
            assertThat(eventos).contains("Lyra recuperou 5 de mana (35/50).");
        }

        @Test
        @DisplayName("com mana cheia não regenera nem narra recuperação")
        void manaNaoPassaDoMaximo() {
            List<String> eventos = mago.atacar(alvo);

            assertThat(mago.getMana()).isEqualTo(50);
            assertThat(eventos).hasSize(1);
        }
    }

    @Nested
    @DisplayName("Habilidade Bola de Fogo")
    class BolaDeFogo {

        @Test
        @DisplayName("consome 20 de mana e causa 35 + bônus de dano")
        void bolaDeFogoConsomeMana() {
            equipar(new Arma("Cajado de Aprendiz", 10, 2));

            List<String> eventos = mago.usarHabilidade(alvo);

            assertThat(mago.getMana()).isEqualTo(50 - Mago.CUSTO_BOLA_DE_FOGO);
            assertThat(alvo.getVida()).isEqualTo(200 - 37);
            assertThat(eventos).containsExactly(
                "Lyra conjura Bola de Fogo em Boneco de Treino! Dano causado: 37",
                "Mana restante: 30/50");
        }

        @Test
        @DisplayName("não custa vida")
        void bolaDeFogoNaoCustaVida() {
            mago.usarHabilidade(alvo);

            assertThat(mago.getVida()).isEqualTo(85);
        }

        @Test
        @DisplayName("sem mana suficiente lança ManaInsuficienteException")
        void semMana() {
            mago.usarHabilidade(alvo);
            mago.usarHabilidade(alvo);
            int vidaDoAlvo = alvo.getVida();

            assertThat(mago.getMana()).isEqualTo(10);
            assertThatThrownBy(() -> mago.usarHabilidade(alvo))
                .isInstanceOf(ManaInsuficienteException.class)
                .hasMessageContaining("precisa de 20, tem 10");
            assertThat(mago.getMana()).isEqualTo(10);
            assertThat(alvo.getVida()).isEqualTo(vidaDoAlvo);
        }

        @Test
        @DisplayName("ataques normais recuperam mana para voltar a usar a habilidade")
        void recuperarManaAtacando() {
            mago.usarHabilidade(alvo);
            mago.usarHabilidade(alvo);
            mago.atacar(alvo);
            mago.atacar(alvo);

            assertThat(mago.getMana()).isEqualTo(20);
            mago.usarHabilidade(alvo);
            assertThat(mago.getMana()).isZero();
        }
    }

    @Test
    @DisplayName("recuperarMana respeita o máximo e devolve o quanto recuperou")
    void recuperarMana() {
        mago.usarHabilidade(alvo);

        assertThat(mago.recuperarMana(100)).isEqualTo(20);
        assertThat(mago.getMana()).isEqualTo(50);
        assertThat(mago.recuperarMana(-10)).isZero();
    }

    @Test
    @DisplayName("mago também cura com poção, sem passar da vida máxima")
    void magoBebePocao() {
        mago.adicionarItem(new Pocao("Poção de Cura", 20, 30));
        mago.receberDano(20);

        mago.beberPocao();

        assertThat(mago.getVida()).isEqualTo(85);
        assertThat(mago.getPocoes()).isEmpty();
    }
}
