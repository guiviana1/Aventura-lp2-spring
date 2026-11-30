package lp2.aventura.spring.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import lp2.aventura.spring.arvore.ArvoreBinaria;
import lp2.aventura.spring.arvore.Direcao;
import lp2.aventura.spring.model.cenario.Cenario;
import lp2.aventura.spring.model.inimigo.Inimigo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("MapaService")
class MapaServiceTest {
    private MapaService mapaService;
    private ArvoreBinaria<Cenario> mapa;

    @BeforeEach
    void preparar() {
        mapaService = new MapaService(RandomFixo.semAtaqueDuplo());
        mapa = mapaService.criarMapa();
    }

    private List<String> nomes(List<Cenario> cenarios) {
        return cenarios.stream().map(Cenario::getNome).toList();
    }

    @Test
    @DisplayName("o mapa tem 7 cenários, altura 3 e 4 finais")
    void estruturaDoMapa() {
        assertThat(mapa.tamanho()).isEqualTo(7);
        assertThat(mapa.altura()).isEqualTo(3);
        assertThat(nomes(mapa.folhas())).containsExactly(
            MapaService.CRIPTA, MapaService.TORRE, MapaService.COVIL, MapaService.MINA);
    }

    @Test
    @DisplayName("a raiz é a Floresta Sombria e as escolhas levam ao Pântano e à Caverna")
    void raizEEscolhas() {
        assertThat(mapa.getRaiz().getValor().getNome()).isEqualTo(MapaService.FLORESTA);
        assertThat(mapa.getRaiz().getEscolha()).isNull();
        assertThat(mapa.getRaiz().filho(Direcao.ESQUERDA).getValor().getNome()).isEqualTo(MapaService.PANTANO);
        assertThat(mapa.getRaiz().filho(Direcao.ESQUERDA).getEscolha()).isEqualTo("Seguir a trilha do rio");
        assertThat(mapa.getRaiz().filho(Direcao.DIREITA).getValor().getNome()).isEqualTo(MapaService.CAVERNA);
        assertThat(mapa.getRaiz().filho(Direcao.DIREITA).getEscolha()).isEqualTo("Subir a encosta rochosa");
    }

    @Test
    @DisplayName("só as folhas são finais da aventura")
    void finaisSaoFolhas() {
        List<Cenario> finais = mapa.preOrdem().stream().filter(Cenario::isFinalDaAventura).toList();

        assertThat(finais).containsExactlyElementsOf(mapa.folhas());
    }

    @Test
    @DisplayName("cada cenário tem seu chefe, na ordem da pré-ordem")
    void chefes() {
        List<String> chefes = mapa.preOrdem().stream()
            .map(cenario -> cenario.getChefe().getNome())
            .toList();

        assertThat(chefes).containsExactly("Goblin da Floresta", "Lobo do Pântano", "Rei Esqueleto",
            "Lich da Torre", "Troll da Caverna", "Dragão Ancião", "Troll Rei");
    }

    @Test
    @DisplayName("os tipos de inimigo variam entre os cenários")
    void tiposDeInimigo() {
        List<String> tipos = mapa.preOrdem().stream()
            .flatMap(cenario -> cenario.getInimigos().stream())
            .map(Inimigo::getTipo)
            .distinct()
            .toList();

        assertThat(tipos).containsExactlyInAnyOrder("goblin", "lobo", "esqueleto", "troll", "dragao");
    }

    @Test
    @DisplayName("os nomes dos inimigos não se repetem no mapa")
    void nomesUnicos() {
        List<String> nomes = mapa.preOrdem().stream()
            .flatMap(cenario -> cenario.getInimigos().stream())
            .map(Inimigo::getNome)
            .toList();

        assertThat(nomes).hasSize(11).doesNotHaveDuplicates();
    }

    @Test
    @DisplayName("cada chamada cria um mapa novo, com inimigos novos")
    void mapaNovoACadaPartida() {
        ArvoreBinaria<Cenario> outro = mapaService.criarMapa();
        Inimigo goblinDoPrimeiro = mapa.getRaiz().getValor().getInimigoAtual();

        goblinDoPrimeiro.receberDano(1000);

        Inimigo goblinDoSegundo = outro.getRaiz().getValor().getInimigoAtual();
        assertThat(goblinDoSegundo).isNotSameAs(goblinDoPrimeiro);
        assertThat(goblinDoSegundo.getVida()).isEqualTo(goblinDoSegundo.getVidaMaxima());
    }

    @Test
    @DisplayName("cada final tem um desfecho diferente")
    void desfechos() {
        List<String> titulos = mapa.folhas().stream()
            .map(cenario -> mapaService.desfecho(cenario).get(0))
            .toList();

        assertThat(titulos).allMatch(titulo -> titulo.startsWith("Final: ")).doesNotHaveDuplicates();
        assertThat(mapa.folhas()).allMatch(cenario -> mapaService.desfecho(cenario).size() == 2);
    }
}
