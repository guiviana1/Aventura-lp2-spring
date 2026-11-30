package lp2.aventura.spring.model.personagem;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import lp2.aventura.spring.exception.AcaoInvalidaException;
import lp2.aventura.spring.exception.ItemIndisponivelException;
import lp2.aventura.spring.exception.ItemNaoUsavelException;
import lp2.aventura.spring.exception.VidaInsuficienteException;
import lp2.aventura.spring.model.inimigo.Esqueleto;
import lp2.aventura.spring.model.inimigo.Inimigo;
import lp2.aventura.spring.model.item.Arma;
import lp2.aventura.spring.model.item.Item;
import lp2.aventura.spring.model.item.Pocao;
import lp2.aventura.spring.model.item.Reliquia;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("Guerreiro")
class GuerreiroTest {
    private Guerreiro guerreiro;
    private Inimigo alvo;

    @BeforeEach
    void preparar() {
        guerreiro = new Guerreiro(1, "Kael");
        // Boneco de treino: muita vida e não revida
        alvo = new Esqueleto("Boneco de Treino", 200, 0);
    }

    @Test
    @DisplayName("começa com vida cheia, sem ouro e sem arma")
    void estadoInicial() {
        assertThat(guerreiro.getVida()).isEqualTo(Guerreiro.VIDA_MAXIMA);
        assertThat(guerreiro.getVidaMaxima()).isEqualTo(120);
        assertThat(guerreiro.getOuro()).isZero();
        assertThat(guerreiro.getArmaEquipada()).isNull();
        assertThat(guerreiro.getClasse()).isEqualTo(ClassePersonagem.GUERREIRO);
        assertThat(guerreiro.getNomeHabilidade()).isEqualTo("Golpe Furioso");
        assertThat(guerreiro.isVivo()).isTrue();
    }

    @Nested
    @DisplayName("Ataque normal")
    class Ataque {

        @Test
        @DisplayName("sem arma causa só o dano base (12)")
        void ataqueSemArma() {
            List<String> eventos = guerreiro.atacar(alvo);

            assertThat(alvo.getVida()).isEqualTo(200 - Guerreiro.DANO_BASE);
            assertThat(eventos).containsExactly("Kael golpeou Boneco de Treino com os punhos. Dano causado: 12");
        }

        @Test
        @DisplayName("com arma equipada soma o bônus da arma ao dano")
        void ataqueComArma() {
            Arma espada = new Arma("Espada Curta", 10, 3);
            guerreiro.adicionarItem(espada);
            guerreiro.equipar(espada);

            List<String> eventos = guerreiro.atacar(alvo);

            assertThat(alvo.getVida()).isEqualTo(200 - 15);
            assertThat(eventos).containsExactly("Kael golpeou Boneco de Treino com Espada Curta. Dano causado: 15");
        }

        @Test
        @DisplayName("trocar para uma arma melhor aumenta o dano")
        void armaMelhorAumentaDano() {
            Arma espada = new Arma("Espada Curta", 10, 3);
            Arma machado = new Arma("Machado de Guerra", 45, 8);
            guerreiro.adicionarItem(espada);
            guerreiro.adicionarItem(machado);
            guerreiro.equipar(espada);
            guerreiro.atacar(alvo);
            int vidaDepoisDaEspada = alvo.getVida();

            String mensagem = guerreiro.equipar(machado);
            guerreiro.atacar(alvo);

            assertThat(mensagem).isEqualTo("Kael equipou Machado de Guerra.");
            assertThat(guerreiro.getArmaEquipada()).isEqualTo(machado);
            assertThat(vidaDepoisDaEspada - alvo.getVida()).isEqualTo(12 + 8);
        }
    }

    @Nested
    @DisplayName("Habilidade Golpe Furioso")
    class GolpeFurioso {

        @Test
        @DisplayName("sacrifica 15 de vida e causa (12 + bônus) x 2 + 5 de dano")
        void golpeFuriosoCustaVida() {
            Arma espada = new Arma("Espada Curta", 10, 3);
            guerreiro.adicionarItem(espada);
            guerreiro.equipar(espada);

            List<String> eventos = guerreiro.usarHabilidade(alvo);

            assertThat(guerreiro.getVida()).isEqualTo(120 - Guerreiro.CUSTO_GOLPE_FURIOSO);
            assertThat(alvo.getVida()).isEqualTo(200 - ((12 + 3) * 2 + 5));
            assertThat(eventos).containsExactly(
                "Kael sacrifica 15 de vida e entra em fúria!",
                "Kael desfere Golpe Furioso em Boneco de Treino. Dano causado: 35");
        }

        @Test
        @DisplayName("lança VidaInsuficienteException quando a vida é 15 ou menos")
        void golpeFuriosoSemVida() {
            guerreiro.receberDano(105);

            assertThatThrownBy(() -> guerreiro.usarHabilidade(alvo))
                .isInstanceOf(VidaInsuficienteException.class)
                .hasMessageContaining("Golpe Furioso");
            // Nada muda quando a habilidade falha
            assertThat(guerreiro.getVida()).isEqualTo(15);
            assertThat(alvo.getVida()).isEqualTo(200);
        }

        @Test
        @DisplayName("com 16 de vida ainda consegue usar e fica com 1")
        void golpeFuriosoNoLimite() {
            guerreiro.receberDano(104);

            guerreiro.usarHabilidade(alvo);

            assertThat(guerreiro.getVida()).isEqualTo(1);
            assertThat(guerreiro.isVivo()).isTrue();
        }
    }

    @Nested
    @DisplayName("Dano e cura")
    class DanoECura {

        @Test
        @DisplayName("receber dano nunca deixa a vida negativa")
        void danoNaoFicaNegativo() {
            guerreiro.receberDano(500);

            assertThat(guerreiro.getVida()).isZero();
            assertThat(guerreiro.isVivo()).isFalse();
        }

        @Test
        @DisplayName("curar não passa da vida máxima e devolve o quanto recuperou")
        void curarLimitadoAVidaMaxima() {
            guerreiro.receberDano(10);

            int recuperado = guerreiro.curar(50);

            assertThat(recuperado).isEqualTo(10);
            assertThat(guerreiro.getVida()).isEqualTo(120);
            assertThat(guerreiro.isVidaCheia()).isTrue();
        }

        @Test
        @DisplayName("curar com valor negativo não tira vida")
        void curarNegativo() {
            guerreiro.receberDano(10);

            assertThat(guerreiro.curar(-5)).isZero();
            assertThat(guerreiro.getVida()).isEqualTo(110);
        }

        @Test
        @DisplayName("beber poção recupera vida e remove a poção do inventário")
        void beberPocao() {
            guerreiro.adicionarItem(new Pocao("Poção de Cura", 20, 30));
            guerreiro.adicionarItem(new Pocao("Poção de Cura", 20, 30));
            guerreiro.receberDano(50);

            String mensagem = guerreiro.beberPocao();

            assertThat(guerreiro.getVida()).isEqualTo(100);
            assertThat(guerreiro.getPocoes()).hasSize(1);
            assertThat(mensagem).isEqualTo("Kael usou Poção de Cura e recuperou 30 de vida (100/120).");
        }

        @Test
        @DisplayName("poção perto da vida máxima recupera só o que falta")
        void pocaoLimitada() {
            guerreiro.adicionarItem(new Pocao("Poção de Cura", 20, 30));
            guerreiro.receberDano(5);

            String mensagem = guerreiro.beberPocao();

            assertThat(guerreiro.getVida()).isEqualTo(120);
            assertThat(mensagem).contains("recuperou 5 de vida");
        }

        @Test
        @DisplayName("sem poções lança ItemIndisponivelException")
        void semPocao() {
            guerreiro.receberDano(50);

            assertThatThrownBy(() -> guerreiro.beberPocao())
                .isInstanceOf(ItemIndisponivelException.class)
                .hasMessage("Nenhuma poção disponível no inventário.");
        }

        @Test
        @DisplayName("poção com a vida cheia é recusada e continua no inventário")
        void pocaoComVidaCheia() {
            guerreiro.adicionarItem(new Pocao("Poção de Cura", 20, 30));

            assertThatThrownBy(() -> guerreiro.beberPocao())
                .isInstanceOf(AcaoInvalidaException.class)
                .hasMessage("Kael já está com a vida cheia.");
            assertThat(guerreiro.getPocoes()).hasSize(1);
        }
    }

    @Nested
    @DisplayName("Inventário e encapsulamento")
    class InventarioDoHeroi {

        @Test
        @DisplayName("a lista devolvida é uma cópia: alterá-la não muda o inventário")
        void listaDoInventarioEhCopia() {
            guerreiro.adicionarItem(new Pocao("Poção de Cura", 20, 30));
            List<Item> copia = guerreiro.getItens();

            copia.clear();
            copia.add(new Arma("Arma Falsa", 0, 999));

            assertThat(guerreiro.getItens().size()).isEqualTo(1);
            assertThat(guerreiro.getItens()).extracting(Item::getNome).containsExactly("Poção de Cura");
        }

        @Test
        @DisplayName("não equipa uma arma que não está no inventário")
        void equiparArmaForaDoInventario() {
            Arma lendaria = new Arma("Lâmina Lendária", 500, 50);

            assertThatThrownBy(() -> guerreiro.equipar(lendaria))
                .isInstanceOf(ItemIndisponivelException.class)
                .hasMessageContaining("não está no inventário");
            assertThat(guerreiro.getArmaEquipada()).isNull();
        }

        @Test
        @DisplayName("equipa a arma do inventário, não uma cópia falsificada com o mesmo nome")
        void equiparUsaArmaDoInventario() {
            Arma espada = new Arma("Espada Curta", 10, 3);
            guerreiro.adicionarItem(espada);

            guerreiro.equipar(new Arma("Espada Curta", 0, 999));

            assertThat(guerreiro.getArmaEquipada()).isSameAs(espada);
            guerreiro.atacar(alvo);
            assertThat(alvo.getVida()).isEqualTo(200 - (Guerreiro.DANO_BASE + 3));
        }

        @Test
        @DisplayName("usar item pela posição: poção funciona, arma não é usável")
        void usarItemPorPosicao() {
            guerreiro.adicionarItem(new Arma("Espada Curta", 10, 3));
            guerreiro.adicionarItem(new Pocao("Poção de Cura", 20, 30));
            guerreiro.receberDano(40);

            assertThatThrownBy(() -> guerreiro.usarItem(1)).isInstanceOf(ItemNaoUsavelException.class);
            guerreiro.usarItem(2);

            assertThat(guerreiro.getVida()).isEqualTo(110);
            assertThat(guerreiro.getItens().size()).isEqualTo(1);
        }

        @Test
        @DisplayName("posição inexistente lança ItemIndisponivelException")
        void posicaoInexistente() {
            guerreiro.adicionarItem(new Pocao("Poção de Cura", 20, 30));

            assertThatThrownBy(() -> guerreiro.itemNaPosicao(0)).isInstanceOf(ItemIndisponivelException.class);
            assertThatThrownBy(() -> guerreiro.usarItem(2))
                .isInstanceOf(ItemIndisponivelException.class)
                .hasMessage("Não existe item na posição 2.");
        }

        @Test
        @DisplayName("relíquias não podem ser usadas, mas contam no valor do inventário")
        void reliquiaNaoUsavel() {
            guerreiro.adicionarItem(new Reliquia("Coroa Antiga", 150, "Uma coroa rachada."));
            guerreiro.adicionarItem(new Pocao("Poção de Cura", 20, 30));

            assertThatThrownBy(() -> guerreiro.usarItem(1)).isInstanceOf(ItemNaoUsavelException.class);
            assertThat(guerreiro.getValorInventario()).isEqualTo(170);
        }

        @Test
        @DisplayName("ouro só aumenta com valores positivos")
        void adicionarOuro() {
            guerreiro.adicionarOuro(30);
            guerreiro.adicionarOuro(-10);

            assertThat(guerreiro.getOuro()).isEqualTo(30);
        }
    }
}
