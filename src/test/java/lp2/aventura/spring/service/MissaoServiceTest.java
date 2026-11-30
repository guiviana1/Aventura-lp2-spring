package lp2.aventura.spring.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import lp2.aventura.spring.arvore.ArvoreBinaria;
import lp2.aventura.spring.model.cenario.Cenario;
import lp2.aventura.spring.model.item.Arma;
import lp2.aventura.spring.model.item.Item;
import lp2.aventura.spring.model.item.Reliquia;
import lp2.aventura.spring.model.missao.EstadoMissao;
import lp2.aventura.spring.model.missao.Missao;
import lp2.aventura.spring.model.personagem.Guerreiro;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("MissaoService")
class MissaoServiceTest {
    private MissaoService missaoService;
    private ArvoreBinaria<Cenario> mapa;
    private List<Missao> missoes;

    @BeforeEach
    void preparar() {
        missaoService = new MissaoService();
        mapa = new MapaService(RandomFixo.semAtaqueDuplo()).criarMapa();
        missoes = missaoService.criarMissoes(mapa);
    }

    @Test
    @DisplayName("cria uma missão por cenário, mirando o chefe de cada um")
    void umaMissaoPorCenario() {
        assertThat(missoes).extracting(Missao::getTitulo).containsExactly(
            "Problemas na Floresta", "Uivos na Névoa", "Ossos Inquietos", "A Queda do Lich",
            "O Gigante de Cristal", "Matador de Dragões", "O Coração da Montanha");
        assertThat(missoes).extracting(Missao::getAlvo)
            .containsExactlyElementsOf(mapa.preOrdem().stream().map(Cenario::getChefe).toList());
        assertThat(missoes).allMatch(missao -> missao.getEstado() == EstadoMissao.PENDENTE);
        assertThat(missoes.get(0).getDescricao()).isEqualTo("Derrote o Goblin da Floresta");
    }

    @Test
    @DisplayName("missões do meio dão arma e poção; missões finais dão relíquia")
    void recompensas() {
        Missao pantano = missoes.get(1);
        Missao cripta = missoes.get(2);

        assertThat(pantano.getRecompensas()).hasSize(2);
        assertThat(pantano.getRecompensa()).isInstanceOf(Arma.class);
        assertThat(cripta.getRecompensa()).isInstanceOf(Reliquia.class);
        assertThat(cripta.getOuroRecompensa()).isGreaterThan(pantano.getOuroRecompensa());
    }

    @Test
    @DisplayName("concluir dá ouro e itens ao herói e é ignorado se a missão é nula")
    void concluir() {
        Guerreiro heroi = new Guerreiro(1, "Kael");
        Missao pantano = missoes.get(1);

        List<String> eventos = missaoService.concluir(pantano, heroi);

        assertThat(eventos).containsExactly("Missão concluída: Uivos na Névoa",
            "Recompensa: 30 moedas e Espada de Ferro, Poção de Cura");
        assertThat(heroi.getOuro()).isEqualTo(30);
        assertThat(heroi.getItens()).extracting(Item::getNome)
            .containsExactly("Espada de Ferro", "Poção de Cura");
        assertThat(missaoService.concluir(pantano, heroi)).isEmpty();
        assertThat(missaoService.concluir(null, heroi)).isEmpty();
        assertThat(heroi.getOuro()).isEqualTo(30);
    }
}
