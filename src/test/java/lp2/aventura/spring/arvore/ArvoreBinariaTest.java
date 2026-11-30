package lp2.aventura.spring.arvore;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Optional;
import lp2.aventura.spring.exception.CaminhoInvalidoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Árvore binária de decisão")
class ArvoreBinariaTest {
    private ArvoreBinaria<String> arvore;
    private NoArvore<String> raiz;
    private NoArvore<String> pantano;
    private NoArvore<String> caverna;

    //            Floresta
    //          /          \
    //     Pântano        Caverna
    //     /     \        /     \
    //  Cripta  Torre  Covil   Mina
    @BeforeEach
    void preparar() {
        arvore = new ArvoreBinaria<>();
        raiz = arvore.definirRaiz("Floresta");
        pantano = arvore.inserirEsquerda(raiz, "Seguir o rio", "Pântano");
        caverna = arvore.inserirDireita(raiz, "Subir a encosta", "Caverna");
        arvore.inserirEsquerda(pantano, "Explorar as ruínas", "Cripta");
        arvore.inserirDireita(pantano, "Ir até a torre", "Torre");
        arvore.inserirEsquerda(caverna, "Seguir o calor", "Covil");
        arvore.inserirDireita(caverna, "Descer aos túneis", "Mina");
    }

    @Nested
    @DisplayName("Árvore vazia e com um nó")
    class Pequena {

        @Test
        @DisplayName("árvore vazia tem altura 0, tamanho 0 e nenhuma folha")
        void arvoreVazia() {
            ArvoreBinaria<String> vazia = new ArvoreBinaria<>();

            assertThat(vazia.isVazia()).isTrue();
            assertThat(vazia.altura()).isZero();
            assertThat(vazia.tamanho()).isZero();
            assertThat(vazia.preOrdem()).isEmpty();
            assertThat(vazia.folhas()).isEmpty();
            assertThat(vazia.buscar(valor -> true)).isEmpty();
        }

        @Test
        @DisplayName("só a raiz: altura 1 e a raiz é folha")
        void soRaiz() {
            ArvoreBinaria<String> unica = new ArvoreBinaria<>();
            NoArvore<String> no = unica.definirRaiz("Vila");

            assertThat(unica.isVazia()).isFalse();
            assertThat(unica.altura()).isEqualTo(1);
            assertThat(unica.tamanho()).isEqualTo(1);
            assertThat(unica.folhas()).containsExactly("Vila");
            assertThat(no.isFolha()).isTrue();
            assertThat(no.getEscolha()).isNull();
        }
    }

    @Test
    @DisplayName("altura e tamanho são calculados recursivamente")
    void alturaETamanho() {
        assertThat(arvore.altura()).isEqualTo(3);
        assertThat(arvore.tamanho()).isEqualTo(7);
    }

    @Test
    @DisplayName("um galho mais comprido define a altura")
    void alturaDesbalanceada() {
        NoArvore<String> mina = arvore.buscar("Mina"::equals).orElseThrow();
        NoArvore<String> fundo = arvore.inserirEsquerda(mina, "Descer mais", "Fundo da Mina");
        arvore.inserirDireita(fundo, "Cavar", "Abismo");

        assertThat(arvore.altura()).isEqualTo(5);
        assertThat(arvore.tamanho()).isEqualTo(9);
    }

    @Test
    @DisplayName("pré-ordem visita nó, depois esquerda, depois direita")
    void preOrdem() {
        assertThat(arvore.preOrdem())
            .containsExactly("Floresta", "Pântano", "Cripta", "Torre", "Caverna", "Covil", "Mina");
    }

    @Test
    @DisplayName("folhas são os finais da aventura, da esquerda para a direita")
    void folhas() {
        assertThat(arvore.folhas()).containsExactly("Cripta", "Torre", "Covil", "Mina");
    }

    @Test
    @DisplayName("buscar encontra o nó pelo critério ou devolve vazio")
    void buscar() {
        Optional<NoArvore<String>> torre = arvore.buscar(valor -> valor.startsWith("T"));
        Optional<NoArvore<String>> inexistente = arvore.buscar("Castelo"::equals);

        assertThat(torre).isPresent();
        assertThat(torre.get().getValor()).isEqualTo("Torre");
        assertThat(torre.get().getEscolha()).isEqualTo("Ir até a torre");
        assertThat(inexistente).isEmpty();
    }

    @Test
    @DisplayName("filho(Direcao) desce para a esquerda ou para a direita")
    void filhoPorDirecao() {
        assertThat(raiz.filho(Direcao.ESQUERDA)).isSameAs(pantano);
        assertThat(raiz.filho(Direcao.DIREITA)).isSameAs(caverna);
        assertThat(raiz.getEsquerda()).isSameAs(pantano);
        assertThat(caverna.filho(Direcao.DIREITA).getValor()).isEqualTo("Mina");
        assertThat(caverna.filho(Direcao.DIREITA).filho(Direcao.ESQUERDA)).isNull();
        assertThat(raiz.isFolha()).isFalse();
        assertThat(pantano.getEscolha()).isEqualTo("Seguir o rio");
    }

    @Test
    @DisplayName("inserir sem nó pai lança IllegalArgumentException")
    void inserirSemPai() {
        assertThatThrownBy(() -> arvore.inserirEsquerda(null, "x", "Nada"))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> arvore.inserirDireita(null, "x", "Nada"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("não sobrescreve um caminho que já existe")
    void naoSobrescreveFilho() {
        assertThatThrownBy(() -> arvore.inserirEsquerda(raiz, "Outro rio", "Lago"))
            .isInstanceOf(IllegalStateException.class);
        assertThat(raiz.getEsquerda()).isSameAs(pantano);
    }

    @Test
    @DisplayName("buscar a partir de um nó olha só a subárvore dele")
    void buscarNaSubarvore() {
        assertThat(arvore.buscar(caverna, "Mina"::equals)).isPresent();
        assertThat(arvore.buscar(caverna, "Torre"::equals)).isEmpty();
    }

    @Nested
    @DisplayName("Direcao")
    class DirecaoTest {

        @ParameterizedTest(name = "\"{0}\" vira {1}")
        @CsvSource({"esquerda, ESQUERDA", "ESQUERDA, ESQUERDA", "e, ESQUERDA", "1, ESQUERDA",
            "direita, DIREITA", "Direita, DIREITA", "D, DIREITA", "2, DIREITA", "'  direita  ', DIREITA"})
        @DisplayName("aceita nome, letra ou número sem diferenciar maiúsculas")
        void converteTexto(String texto, Direcao esperada) {
            assertThat(Direcao.de(texto)).isEqualTo(esperada);
        }

        @ParameterizedTest(name = "\"{0}\" é inválida")
        @ValueSource(strings = {"cima", "3", "", "  ", "esq"})
        @DisplayName("texto inválido lança CaminhoInvalidoException")
        void direcaoInvalida(String texto) {
            assertThatThrownBy(() -> Direcao.de(texto)).isInstanceOf(CaminhoInvalidoException.class);
        }

        @Test
        @DisplayName("direção nula lança CaminhoInvalidoException")
        void direcaoNula() {
            assertThatThrownBy(() -> Direcao.de(null))
                .isInstanceOf(CaminhoInvalidoException.class)
                .hasMessageContaining("esquerda ou direita");
        }

        @Test
        @DisplayName("rótulo é o nome em minúsculas")
        void rotulo() {
            assertThat(Direcao.ESQUERDA.rotulo()).isEqualTo("esquerda");
            assertThat(Direcao.DIREITA.rotulo()).isEqualTo("direita");
        }
    }
}
