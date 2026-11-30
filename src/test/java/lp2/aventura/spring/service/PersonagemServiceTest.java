package lp2.aventura.spring.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import lp2.aventura.spring.exception.AcaoInvalidaException;
import lp2.aventura.spring.exception.ItemIndisponivelException;
import lp2.aventura.spring.exception.ItemNaoUsavelException;
import lp2.aventura.spring.exception.PersonagemNaoEncontradoException;
import lp2.aventura.spring.model.item.Arma;
import lp2.aventura.spring.model.item.Item;
import lp2.aventura.spring.model.personagem.ClassePersonagem;
import lp2.aventura.spring.model.personagem.Guerreiro;
import lp2.aventura.spring.model.personagem.Mago;
import lp2.aventura.spring.model.personagem.Personagem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("PersonagemService")
class PersonagemServiceTest {
    private PersonagemService personagemService;

    @BeforeEach
    void preparar() {
        personagemService = new PersonagemService();
    }

    @Nested
    @DisplayName("Criação de heróis")
    class Criacao {

        @Test
        @DisplayName("guerreiro começa com Espada Curta equipada e 2 poções")
        void kitDoGuerreiro() {
            Personagem heroi = personagemService.criarHeroi("Kael", ClassePersonagem.GUERREIRO);

            assertThat(heroi).isInstanceOf(Guerreiro.class);
            assertThat(heroi.getItens()).extracting(Item::getNome)
                .containsExactly("Espada Curta", "Poção de Cura", "Poção de Cura");
            assertThat(heroi.getArmaEquipada().getNome()).isEqualTo("Espada Curta");
            assertThat(heroi.getPocoes()).hasSize(2);
        }

        @Test
        @DisplayName("mago começa com Cajado de Aprendiz equipado e 2 poções")
        void kitDoMago() {
            Personagem heroi = personagemService.criarHeroi("Lyra", ClassePersonagem.MAGO);

            assertThat(heroi).isInstanceOf(Mago.class);
            assertThat(heroi.getArmaEquipada().getNome()).isEqualTo("Cajado de Aprendiz");
            assertThat(heroi.getPocoes()).hasSize(2);
        }

        @Test
        @DisplayName("ids são sequenciais e o nome é aparado")
        void idsENome() {
            Personagem primeiro = personagemService.criarHeroi("  Kael  ", ClassePersonagem.GUERREIRO);
            Personagem segundo = personagemService.criarHeroi("Lyra", ClassePersonagem.MAGO);

            assertThat(primeiro.getNome()).isEqualTo("Kael");
            assertThat(segundo.getId()).isEqualTo(primeiro.getId() + 1);
        }

        @Test
        @DisplayName("nome em branco ou longo demais lança AcaoInvalidaException")
        void nomeInvalido() {
            assertThatThrownBy(() -> personagemService.criarHeroi("   ", ClassePersonagem.MAGO))
                .isInstanceOf(AcaoInvalidaException.class);
            assertThatThrownBy(() -> personagemService.criarHeroi(null, ClassePersonagem.MAGO))
                .isInstanceOf(AcaoInvalidaException.class);
            assertThatThrownBy(() -> personagemService.criarHeroi("x".repeat(31), ClassePersonagem.MAGO))
                .isInstanceOf(AcaoInvalidaException.class);
            assertThat(personagemService.listar()).isEmpty();
        }
    }

    @Test
    @DisplayName("buscar personagem inexistente lança PersonagemNaoEncontradoException")
    void personagemInexistente() {
        assertThatThrownBy(() -> personagemService.buscar(99))
            .isInstanceOf(PersonagemNaoEncontradoException.class)
            .hasMessage("Personagem 99 não encontrado.");
    }

    @Test
    @DisplayName("buscar devolve o personagem cadastrado")
    void buscarExistente() {
        Personagem heroi = personagemService.criarHeroi("Kael", ClassePersonagem.GUERREIRO);

        assertThat(personagemService.buscar(heroi.getId())).isSameAs(heroi);
    }

    @Nested
    @DisplayName("Filtros e ranking (streams)")
    class Filtros {
        private Personagem kael;
        private Personagem lyra;
        private Personagem bran;

        @BeforeEach
        void cadastrar() {
            kael = personagemService.criarHeroi("Kael", ClassePersonagem.GUERREIRO);
            lyra = personagemService.criarHeroi("Lyra", ClassePersonagem.MAGO);
            bran = personagemService.criarHeroi("Bran", ClassePersonagem.GUERREIRO);
        }

        @Test
        @DisplayName("listar devolve todos em ordem de id")
        void listar() {
            assertThat(personagemService.listar()).containsExactly(kael, lyra, bran);
        }

        @Test
        @DisplayName("filtra por classe")
        void filtrarPorClasse() {
            assertThat(personagemService.filtrar(ClassePersonagem.GUERREIRO, null)).containsExactly(kael, bran);
            assertThat(personagemService.filtrar(ClassePersonagem.MAGO, null)).containsExactly(lyra);
        }

        @Test
        @DisplayName("filtra por vivos ou mortos e combina com a classe")
        void filtrarPorVivos() {
            bran.receberDano(1000);

            assertThat(personagemService.filtrar(null, true)).containsExactly(kael, lyra);
            assertThat(personagemService.filtrar(null, false)).containsExactly(bran);
            assertThat(personagemService.filtrar(ClassePersonagem.GUERREIRO, true)).containsExactly(kael);
            assertThat(personagemService.filtrar(null, null)).hasSize(3);
        }

        @Test
        @DisplayName("ranking: mais ouro primeiro e, no empate, mais vida")
        void ranking() {
            lyra.adicionarOuro(100);
            kael.adicionarOuro(50);
            bran.adicionarOuro(50);
            kael.receberDano(30);

            assertThat(personagemService.ranking()).containsExactly(lyra, bran, kael);
        }
    }

    @Nested
    @DisplayName("Inventário")
    class Inventario {
        private Personagem heroi;

        @BeforeEach
        void criar() {
            heroi = personagemService.criarHeroi("Kael", ClassePersonagem.GUERREIRO);
        }

        @Test
        @DisplayName("filtra o inventário por tipo; tipo vazio devolve tudo")
        void inventarioPorTipo() {
            assertThat(personagemService.inventarioPorTipo(heroi, "pocao")).hasSize(2);
            assertThat(personagemService.inventarioPorTipo(heroi, "ARMA")).extracting(Item::getNome)
                .containsExactly("Espada Curta");
            assertThat(personagemService.inventarioPorTipo(heroi, "reliquia")).isEmpty();
            assertThat(personagemService.inventarioPorTipo(heroi, "")).hasSize(3);
            assertThat(personagemService.inventarioPorTipo(heroi, null)).hasSize(3);
        }

        @Test
        @DisplayName("usar item pela posição cura e remove a poção")
        void usarItem() {
            heroi.receberDano(40);

            String mensagem = personagemService.usarItem(heroi, 2);

            assertThat(mensagem).contains("recuperou 30 de vida");
            assertThat(heroi.getVida()).isEqualTo(110);
            assertThat(heroi.getItens().size()).isEqualTo(2);
        }

        @Test
        @DisplayName("equipar pela posição só aceita armas")
        void equipar() {
            heroi.adicionarItem(new Arma("Machado de Guerra", 45, 8));

            String mensagem = personagemService.equipar(heroi, 4);

            assertThat(mensagem).isEqualTo("Kael equipou Machado de Guerra.");
            assertThat(heroi.getArmaEquipada().getNome()).isEqualTo("Machado de Guerra");
            assertThatThrownBy(() -> personagemService.equipar(heroi, 2))
                .isInstanceOf(ItemNaoUsavelException.class)
                .hasMessage("Poção de Cura não é uma arma.");
            assertThatThrownBy(() -> personagemService.equipar(heroi, 10))
                .isInstanceOf(ItemIndisponivelException.class);
        }

        @Test
        @DisplayName("lista de itens devolvida não altera o inventário real")
        void listaEhCopia() {
            List<Item> itens = personagemService.inventarioPorTipo(heroi, null);
            List<Item> pocoes = personagemService.inventarioPorTipo(heroi, "pocao");

            itens.clear();
            pocoes.clear();

            assertThat(heroi.getItens().size()).isEqualTo(3);
        }
    }
}
