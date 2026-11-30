package lp2.aventura.spring.model.item;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Inventário (coleções, streams e lambdas)")
class InventarioTest {
    private Inventario<Item> inventario;
    private Arma espada;
    private Arma machado;
    private Pocao pocao;
    private Reliquia coroa;

    @BeforeEach
    void preparar() {
        espada = new Arma("Espada Curta", 10, 3);
        pocao = new Pocao("Poção de Cura", 20, 30);
        coroa = new Reliquia("Coroa do Rei Esqueleto", 150, "Coroa rachada.");
        machado = new Arma("Machado de Guerra", 45, 8);
        inventario = new Inventario<>();
        inventario.adicionar(espada);
        inventario.adicionar(pocao);
        inventario.adicionar(coroa);
        inventario.adicionar(machado);
    }

    @Test
    @DisplayName("começa vazio e conta os itens adicionados")
    void tamanho() {
        assertThat(new Inventario<Item>().isVazio()).isTrue();
        assertThat(inventario.getTamanho()).isEqualTo(4);
        assertThat(inventario.isVazio()).isFalse();
    }

    @Test
    @DisplayName("filtrar devolve só os itens que passam no critério (lambda)")
    void filtrar() {
        List<Item> valiosos = inventario.filtrar(item -> item.getValor() >= 40);

        assertThat(valiosos).containsExactly(coroa, machado);
    }

    @Test
    @DisplayName("buscarPrimeiro encontra o primeiro item do critério ou devolve vazio")
    void buscarPrimeiro() {
        Optional<Item> primeiraArma = inventario.buscarPrimeiro(item -> item instanceof Arma);
        Optional<Item> inexistente = inventario.buscarPrimeiro(item -> item.getNome().startsWith("Escudo"));

        assertThat(primeiraArma).contains(espada);
        assertThat(inexistente).isEmpty();
    }

    @Test
    @DisplayName("doTipo devolve os itens já convertidos para a classe pedida")
    void doTipo() {
        List<Arma> armas = inventario.doTipo(Arma.class);
        List<Usavel> usaveis = inventario.doTipo(Usavel.class);

        assertThat(armas).extracting(Arma::getBonusDano).containsExactly(3, 8);
        assertThat(usaveis).containsExactly(pocao);
        assertThat(inventario.doTipo(Reliquia.class)).containsExactly(coroa);
    }

    @Test
    @DisplayName("ordenar devolve uma nova lista ordenada sem mudar a ordem original")
    void ordenar() {
        List<Item> porValor = inventario.ordenar(Comparator.comparingInt(Item::getValor).reversed());
        List<Item> porNome = inventario.ordenar(Comparator.comparing(Item::getNome));

        assertThat(porValor).containsExactly(coroa, machado, pocao, espada);
        assertThat(porNome).extracting(Item::getNome)
            .containsExactly("Coroa do Rei Esqueleto", "Espada Curta", "Machado de Guerra", "Poção de Cura");
        assertThat(inventario.getItens()).containsExactly(espada, pocao, coroa, machado);
    }

    @Test
    @DisplayName("procurar e remover usam a igualdade por nome")
    void procurarERemover() {
        assertThat(inventario.procurar(new Arma("Espada Curta", 0, 0))).isSameAs(espada);

        assertThat(inventario.remover(pocao)).isTrue();
        assertThat(inventario.remover(pocao)).isFalse();
        assertThat(inventario.procurar(pocao)).isNull();
        assertThat(inventario.getTamanho()).isEqualTo(3);
    }

    @Test
    @DisplayName("getItens devolve uma cópia (encapsulamento)")
    void getItensEhCopia() {
        inventario.getItens().clear();

        assertThat(inventario.getTamanho()).isEqualTo(4);
    }

    @Test
    @DisplayName("cada item sabe descrever a si mesmo e informar seu tipo")
    void descricaoETipo() {
        assertThat(espada.getDescricao()).isEqualTo("Espada Curta (arma, +3 de dano)");
        assertThat(pocao.getDescricao()).isEqualTo("Poção de Cura (poção, cura 30)");
        assertThat(coroa.getDescricao()).isEqualTo("Coroa do Rei Esqueleto (relíquia, vale 150) — Coroa rachada.");
        assertThat(inventario.getItens()).extracting(Item::getTipo).containsExactly("arma", "pocao", "reliquia", "arma");
    }
}
