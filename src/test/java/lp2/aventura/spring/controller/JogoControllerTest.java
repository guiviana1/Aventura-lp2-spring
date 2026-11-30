package lp2.aventura.spring.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import lp2.aventura.spring.model.Partida;
import lp2.aventura.spring.model.personagem.Personagem;
import lp2.aventura.spring.service.JogoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

// Ataques, cura, descanso e movimentação pela API REST
@SpringBootTest(properties = "aventura.cli.enabled=false")
@AutoConfigureMockMvc
class JogoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JogoService jogoService;

    @Test
    void criaPartidaDeGuerreiro() throws Exception {
        mockMvc.perform(post("/jogo").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nomeHeroi\": \"Arthos\", \"classe\": \"GUERREIRO\"}"))
            .andExpect(status().isCreated())
            .andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.situacao").value("EM_ANDAMENTO"))
            .andExpect(jsonPath("$.heroi.nome").value("Arthos"))
            .andExpect(jsonPath("$.heroi.classe").value("GUERREIRO"))
            .andExpect(jsonPath("$.heroi.vida").value(120))
            .andExpect(jsonPath("$.heroi.habilidade").value("Golpe Furioso"))
            .andExpect(jsonPath("$.heroi.mana").doesNotExist())
            .andExpect(jsonPath("$.heroi.armaEquipada.nome").value("Espada Curta"))
            .andExpect(jsonPath("$.heroi.inventario", hasSize(3)))
            .andExpect(jsonPath("$.cenarioAtual.nome").value("Floresta Sombria"))
            .andExpect(jsonPath("$.cenarioAtual.inimigos", hasSize(2)))
            .andExpect(jsonPath("$.inimigoAtual.nome").value("Goblin Batedor"))
            .andExpect(jsonPath("$.opcoesDeCaminho.esquerda").value("Seguir a trilha do rio → Pântano Nebuloso"))
            .andExpect(jsonPath("$.opcoesDeCaminho.direita").value("Subir a encosta rochosa → Caverna de Cristal"))
            .andExpect(jsonPath("$.caminhoPercorrido", contains("Floresta Sombria")))
            .andExpect(jsonPath("$.missoes", hasSize(7)))
            .andExpect(jsonPath("$.ultimosEventos[0]").value("=== AVENTURA SOLO ==="))
            .andExpect(jsonPath("$.ultimosEventos", hasItem("Você encontrou: Goblin Batedor")))
            .andExpect(jsonPath("$.mapa").doesNotExist());
    }

    @Test
    void criaPartidaDeMago() throws Exception {
        mockMvc.perform(post("/jogo").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nomeHeroi\": \"Lyra\", \"classe\": \"mago\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.heroi.classe").value("MAGO"))
            .andExpect(jsonPath("$.heroi.vida").value(85))
            .andExpect(jsonPath("$.heroi.mana").value(50))
            .andExpect(jsonPath("$.heroi.manaMaxima").value(50))
            .andExpect(jsonPath("$.heroi.habilidade").value("Bola de Fogo"))
            .andExpect(jsonPath("$.heroi.armaEquipada.nome").value("Cajado de Aprendiz"));
    }

    @Test
    void semCorpoUsaHeroiPadrao() throws Exception {
        mockMvc.perform(post("/jogo"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.heroi.nome").value("Kael"))
            .andExpect(jsonPath("$.heroi.classe").value("GUERREIRO"));
    }

    @Test
    void listaEFiltraPartidasPorSituacao() throws Exception {
        long id = criarPartida("Derrotado", "GUERREIRO");
        jogoService.buscar(id).perder();

        mockMvc.perform(get("/jogo"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].id", hasItem((int) id)));
        mockMvc.perform(get("/jogo").param("situacao", "DERROTA"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].id", hasItem((int) id)))
            .andExpect(jsonPath("$[*].situacao", everyItem(org.hamcrest.Matchers.is("DERROTA"))));
        mockMvc.perform(get("/jogo").param("situacao", "EM_ANDAMENTO"))
            .andExpect(jsonPath("$[*].situacao", everyItem(org.hamcrest.Matchers.is("EM_ANDAMENTO"))));
        // Minúsculas também valem; o resumo traz só os nomes do herói e do cenário
        mockMvc.perform(get("/jogo").param("situacao", "derrota"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].id", hasItem((int) id)))
            .andExpect(jsonPath("$[*].nomeHeroi", hasItem("Derrotado")))
            .andExpect(jsonPath("$[*].nomeCenario", hasItem("Floresta Sombria")));
    }

    @Test
    void guerreiroAtacaOPrimeiroInimigo() throws Exception {
        long id = criarPartida("Arthos", "GUERREIRO");

        // Espada Curta: 12 + 3 = 15 de dano; o Goblin Batedor (25) sobrevive e revida
        mockMvc.perform(post("/jogo/{id}/atacar", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ultimosEventos[0]")
                .value("Arthos golpeou Goblin Batedor com Espada Curta. Dano causado: 15"))
            .andExpect(jsonPath("$.inimigoAtual.nome").value("Goblin Batedor"))
            .andExpect(jsonPath("$.inimigoAtual.vida").value(10))
            .andExpect(jsonPath("$.heroi.vida", lessThanOrEqualTo(115)));
    }

    @Test
    void magoAtacaERecuperaMana() throws Exception {
        long id = criarPartida("Lyra", "MAGO");

        // Rajada Arcana: 9 + 2/2 = 10 de dano
        mockMvc.perform(post("/jogo/{id}/atacar", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ultimosEventos[0]")
                .value("Lyra lançou Rajada Arcana em Goblin Batedor. Dano causado: 10"))
            .andExpect(jsonPath("$.inimigoAtual.vida").value(15));
    }

    @Test
    void golpeFuriosoCustaVidaEDerrubaOBatedor() throws Exception {
        long id = criarPartida("Arthos", "GUERREIRO");

        // (12 + 3) * 2 + 5 = 35 de dano, custa 15 de vida
        mockMvc.perform(post("/jogo/{id}/habilidade", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.heroi.vida").value(105))
            .andExpect(jsonPath("$.ultimosEventos", hasItem("Goblin Batedor foi derrotado.")))
            .andExpect(jsonPath("$.ultimosEventos", hasItem("Surge: Goblin da Floresta")))
            .andExpect(jsonPath("$.inimigoAtual.nome").value("Goblin da Floresta"))
            .andExpect(jsonPath("$.inimigosDerrotados").value(1));
    }

    @Test
    void bolaDeFogoGastaMana() throws Exception {
        long id = criarPartida("Lyra", "MAGO");

        mockMvc.perform(post("/jogo/{id}/habilidade", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.heroi.mana").value(30))
            .andExpect(jsonPath("$.ultimosEventos", hasItem("Goblin Batedor foi derrotado.")));
    }

    @Test
    void curarRecuperaVidaComPocao() throws Exception {
        long id = criarPartida("Arthos", "GUERREIRO");
        limparCenario(id);
        Personagem heroi = jogoService.buscar(id).getHeroi();
        int vidaAntes = heroi.getVida();
        int pocoesAntes = heroi.getPocoes().size();
        assertThat(vidaAntes).isLessThan(heroi.getVidaMaxima());

        // Sem inimigos por perto não há revide: a vida sobe exatamente o que a poção curou
        mockMvc.perform(post("/jogo/{id}/curar", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.heroi.vida").value(Math.min(120, vidaAntes + 30)))
            .andExpect(jsonPath("$.ultimosEventos[0]").value(org.hamcrest.Matchers.startsWith(
                "Arthos usou Poção de Cura e recuperou")));
        assertThat(heroi.getPocoes()).hasSize(pocoesAntes - 1);
    }

    @Test
    void curarComVidaCheiaENaoPermitido() throws Exception {
        long id = criarPartida("Arthos", "GUERREIRO");

        mockMvc.perform(post("/jogo/{id}/curar", id))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.tipo").value("AcaoInvalidaException"))
            .andExpect(jsonPath("$.erro").value("Arthos já está com a vida cheia."));
    }

    @Test
    void curarSemPocoesDaItemIndisponivel() throws Exception {
        long id = criarPartida("Arthos", "GUERREIRO");
        limparCenario(id);
        Personagem heroi = jogoService.buscar(id).getHeroi();
        while (!heroi.getPocoes().isEmpty()) {
            heroi.receberDano(30);
            mockMvc.perform(post("/jogo/{id}/curar", id)).andExpect(status().isOk());
        }
        heroi.receberDano(10);

        mockMvc.perform(post("/jogo/{id}/curar", id))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.tipo").value("ItemIndisponivelException"))
            .andExpect(jsonPath("$.erro").value("Nenhuma poção disponível no inventário."));
    }

    @Test
    void descansarSoComCenarioLimpoEUmaVez() throws Exception {
        long id = criarPartida("Arthos", "GUERREIRO");

        mockMvc.perform(post("/jogo/{id}/descansar", id))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.tipo").value("AcaoInvalidaException"));

        limparCenario(id);
        int vidaAntes = jogoService.buscar(id).getHeroi().getVida();
        mockMvc.perform(post("/jogo/{id}/descansar", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.heroi.vida").value(Math.min(120, vidaAntes + 30)))
            .andExpect(jsonPath("$.descansouNoCenario").value(true))
            .andExpect(jsonPath("$.ultimosEventos[0]").value(org.hamcrest.Matchers.startsWith(
                "Arthos acende uma fogueira e descansa.")));

        mockMvc.perform(post("/jogo/{id}/descansar", id))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.erro").value("Você já descansou neste cenário. Avance para descansar de novo."));
    }

    @Test
    void limparAFlorestaConcluiAMissaoELiberaOsCaminhos() throws Exception {
        long id = criarPartida("Arthos", "GUERREIRO");
        limparCenario(id);

        mockMvc.perform(get("/jogo/{id}", id))
            .andExpect(jsonPath("$.inimigoAtual").doesNotExist())
            .andExpect(jsonPath("$.cenarioAtual.limpo").value(true))
            .andExpect(jsonPath("$.heroi.ouro").value(20))
            .andExpect(jsonPath("$.ultimosEventos", hasItem("Missão concluída: Problemas na Floresta")))
            .andExpect(jsonPath("$.ultimosEventos", hasItem("Floresta Sombria está livre! Escolha seu caminho:")));
        mockMvc.perform(get("/jogo/{id}/missoes", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].titulo").value("Problemas na Floresta"))
            .andExpect(jsonPath("$[0].alvo").value("Goblin da Floresta"))
            .andExpect(jsonPath("$[0].estado").value("CONCLUIDA"))
            .andExpect(jsonPath("$[1].estado").value("PENDENTE"));
    }

    @Test
    void avancarPelaEsquerdaChegaAoPantano() throws Exception {
        long id = criarPartida("Arthos", "GUERREIRO");
        limparCenario(id);

        mockMvc.perform(post("/jogo/{id}/avancar/{direcao}", id, "esquerda"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.cenarioAtual.nome").value("Pântano Nebuloso"))
            .andExpect(jsonPath("$.caminhoPercorrido", contains("Floresta Sombria", "Pântano Nebuloso")))
            .andExpect(jsonPath("$.inimigoAtual.nome").value("Lobo do Pântano"))
            .andExpect(jsonPath("$.opcoesDeCaminho.esquerda").value("Explorar as ruínas → Cripta Esquecida"))
            .andExpect(jsonPath("$.ultimosEventos[0]").value("Arthos decide: Seguir a trilha do rio."))
            .andExpect(jsonPath("$.ultimosEventos", hasItem("--- Pântano Nebuloso ---")));
    }

    @Test
    void avancarPelaDireitaChegaACaverna() throws Exception {
        long id = criarPartida("Lyra", "MAGO");
        limparCenario(id);

        mockMvc.perform(post("/jogo/{id}/avancar/{direcao}", id, "DIREITA"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.cenarioAtual.nome").value("Caverna de Cristal"))
            .andExpect(jsonPath("$.caminhoPercorrido", contains("Floresta Sombria", "Caverna de Cristal")))
            .andExpect(jsonPath("$.inimigoAtual.nome").value("Troll da Caverna"))
            .andExpect(jsonPath("$.opcoesDeCaminho.direita").value("Descer aos túneis → Mina Abandonada"));
    }

    @Test
    void chegarAUmFinalNaoTemMaisCaminhos() throws Exception {
        long id = criarPartida("Arthos", "GUERREIRO");
        limparCenario(id);
        mockMvc.perform(post("/jogo/{id}/avancar/esquerda", id)).andExpect(status().isOk());
        limparCenario(id);
        mockMvc.perform(post("/jogo/{id}/avancar/e", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.cenarioAtual.nome").value("Cripta Esquecida"))
            .andExpect(jsonPath("$.cenarioAtual.finalDaAventura").value(true))
            .andExpect(jsonPath("$.opcoesDeCaminho").isEmpty());

        mockMvc.perform(post("/jogo/{id}/avancar/direita", id))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.tipo").value("CaminhoInvalidoException"));
    }

    @Test
    void naoAvancaComInimigosVivos() throws Exception {
        long id = criarPartida("Arthos", "GUERREIRO");

        mockMvc.perform(post("/jogo/{id}/avancar/esquerda", id))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.tipo").value("AcaoInvalidaException"))
            .andExpect(jsonPath("$.erro").value("Derrote Goblin Batedor antes de avançar."));
    }

    @Test
    void direcaoInvalidaDa400() throws Exception {
        long id = criarPartida("Arthos", "GUERREIRO");
        limparCenario(id);

        mockMvc.perform(post("/jogo/{id}/avancar/norte", id))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.tipo").value("CaminhoInvalidoException"))
            .andExpect(jsonPath("$.erro").value("Direção inválida: norte. Use esquerda ou direita."));
    }

    @Test
    void naoAvancaComVidaInsuficiente() throws Exception {
        long id = criarPartida("Arthos", "GUERREIRO");
        limparCenario(id);
        Personagem heroi = jogoService.buscar(id).getHeroi();
        heroi.receberDano(heroi.getVida() - 10);

        mockMvc.perform(post("/jogo/{id}/avancar/esquerda", id))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.tipo").value("VidaInsuficienteException"));
    }

    @Test
    void bolaDeFogoSemManaDa400() throws Exception {
        long id = criarPartida("Lyra", "MAGO");
        // Duas Bolas de Fogo (37 de dano) limpam a floresta e deixam só 10 de mana
        mockMvc.perform(post("/jogo/{id}/habilidade", id)).andExpect(status().isOk());
        mockMvc.perform(post("/jogo/{id}/habilidade", id)).andExpect(status().isOk());
        mockMvc.perform(post("/jogo/{id}/avancar/esquerda", id)).andExpect(status().isOk());

        mockMvc.perform(post("/jogo/{id}/habilidade", id))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.tipo").value("ManaInsuficienteException"));
    }

    @Test
    void atacarSemInimigosDa400() throws Exception {
        long id = criarPartida("Arthos", "GUERREIRO");
        limparCenario(id);

        mockMvc.perform(post("/jogo/{id}/atacar", id))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.erro").value("Não há inimigos aqui. Avance pelo caminho."));
    }

    @Test
    void inventarioFiltradoPorTipo() throws Exception {
        long id = criarPartida("Arthos", "GUERREIRO");

        mockMvc.perform(get("/jogo/{id}/inventario", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(3)))
            .andExpect(jsonPath("$[*].posicao", contains(1, 2, 3)));
        mockMvc.perform(get("/jogo/{id}/inventario", id).param("tipo", "pocao"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)))
            .andExpect(jsonPath("$[*].tipo", everyItem(org.hamcrest.Matchers.is("pocao"))))
            .andExpect(jsonPath("$[*].posicao", contains(2, 3)));
        mockMvc.perform(get("/jogo/{id}/inventario", id).param("tipo", "arma"))
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].nome").value("Espada Curta"));
    }

    @Test
    void filtroDeTipoAceitaAcentoERecusaTipoInexistente() throws Exception {
        long id = criarPartida("Arthos", "GUERREIRO");

        mockMvc.perform(get("/jogo/{id}/inventario", id).param("tipo", "Poção"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)));
        mockMvc.perform(get("/jogo/{id}/inventario", id).param("tipo", "espada"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.erro").value("Tipo inválido: espada. Use arma, pocao ou reliquia."));
    }

    @Test
    void usarEEquiparItens() throws Exception {
        long id = criarPartida("Arthos", "GUERREIRO");

        mockMvc.perform(post("/jogo/{id}/equipar/1", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ultimosEventos[0]").value("Arthos já está usando Espada Curta."));
        mockMvc.perform(post("/jogo/{id}/equipar/2", id))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.tipo").value("ItemNaoUsavelException"));
        mockMvc.perform(post("/jogo/{id}/usar-item/1", id))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.tipo").value("ItemNaoUsavelException"))
            .andExpect(jsonPath("$.erro").value("Não é possível usar Espada Curta diretamente."));
        mockMvc.perform(post("/jogo/{id}/usar-item/99", id))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.tipo").value("ItemIndisponivelException"))
            .andExpect(jsonPath("$.erro").value("Não existe item na posição 99."));
    }

    @Test
    void consultaOCenarioAtual() throws Exception {
        long id = criarPartida("Arthos", "GUERREIRO");

        mockMvc.perform(get("/jogo/{id}/cenario", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.nome").value("Floresta Sombria"))
            .andExpect(jsonPath("$.finalDaAventura").value(false))
            .andExpect(jsonPath("$.limpo").value(false))
            .andExpect(jsonPath("$.inimigos[*].nome", contains("Goblin Batedor", "Goblin da Floresta")))
            .andExpect(jsonPath("$.inimigos[0].tipo").value("goblin"));
    }

    @Test
    void mapaDaPartidaMarcaOCaminho() throws Exception {
        long id = criarPartida("Arthos", "GUERREIRO");
        mockMvc.perform(get("/jogo/{id}/mapa", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.raiz.atual").value(true))
            .andExpect(jsonPath("$.raiz.visitado").value(true))
            .andExpect(jsonPath("$.raiz.direita.visitado").value(false));

        limparCenario(id);
        mockMvc.perform(post("/jogo/{id}/avancar/direita", id)).andExpect(status().isOk());
        mockMvc.perform(get("/jogo/{id}/mapa", id))
            .andExpect(jsonPath("$.raiz.atual").value(false))
            .andExpect(jsonPath("$.raiz.visitado").value(true))
            .andExpect(jsonPath("$.raiz.direita.nome").value("Caverna de Cristal"))
            .andExpect(jsonPath("$.raiz.direita.atual").value(true))
            .andExpect(jsonPath("$.raiz.direita.visitado").value(true))
            .andExpect(jsonPath("$.raiz.esquerda.visitado").value(false));
    }

    @Test
    void partidaInexistenteDa404() throws Exception {
        mockMvc.perform(get("/jogo/{id}", 999_999))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.erro").value("Partida 999999 não encontrada."))
            .andExpect(jsonPath("$.tipo").value("PartidaNaoEncontradaException"));
        mockMvc.perform(post("/jogo/{id}/atacar", 999_999))
            .andExpect(status().isNotFound());
    }

    @Test
    void partidaEncerradaDa409() throws Exception {
        long id = criarPartida("Arthos", "GUERREIRO");
        Partida partida = jogoService.buscar(id);
        partida.getHeroi().receberDano(1000);
        partida.perder();

        mockMvc.perform(post("/jogo/{id}/atacar", id))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.tipo").value("PartidaEncerradaException"));
        mockMvc.perform(post("/jogo/{id}/avancar/esquerda", id))
            .andExpect(status().isConflict());
        mockMvc.perform(get("/jogo/{id}", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.situacao").value("DERROTA"))
            .andExpect(jsonPath("$.encerrada").value(true));
    }

    @Test
    void classeInvalidaDa400() throws Exception {
        mockMvc.perform(post("/jogo").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nomeHeroi\": \"Arthos\", \"classe\": \"PALADINO\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.tipo").value("AcaoInvalidaException"))
            .andExpect(jsonPath("$.erro").value("Classe inválida: PALADINO. Use GUERREIRO ou MAGO."));
    }

    @Test
    void jsonMalformadoDa400() throws Exception {
        mockMvc.perform(post("/jogo").contentType(MediaType.APPLICATION_JSON).content("{\"nomeHeroi\": "))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.tipo").value("HttpMessageNotReadableException"))
            .andExpect(jsonPath("$.erro").exists());
    }

    @Test
    void errosDoProprioSpringUsamOMesmoFormato() throws Exception {
        long id = criarPartida("Arthos", "GUERREIRO");

        mockMvc.perform(get("/jogo/{id}/atacar", id))
            .andExpect(status().isMethodNotAllowed())
            .andExpect(jsonPath("$.tipo").value("HttpRequestMethodNotSupportedException"))
            .andExpect(jsonPath("$.erro").value("Método GET não é aceito nesta rota. Use POST."));
        mockMvc.perform(post("/jogo/{id}/avancar", id))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.erro").value("Rota não encontrada: POST /jogo/" + id + "/avancar."));
        mockMvc.perform(post("/jogo").contentType(MediaType.TEXT_PLAIN).content("{}"))
            .andExpect(status().isUnsupportedMediaType())
            .andExpect(jsonPath("$.tipo").value("HttpMediaTypeNotSupportedException"));
    }

    @Test
    void clienteQueNaoAceitaJsonNaoCriaPartida() throws Exception {
        int antes = jogoService.listarPartidas().size();

        mockMvc.perform(post("/jogo").accept(MediaType.APPLICATION_XML))
            .andExpect(status().isNotAcceptable());

        assertThat(jogoService.listarPartidas()).hasSize(antes);
    }

    @Test
    void direcaoEmBrancoENomeComQuebraDeLinhaDao400() throws Exception {
        long id = criarPartida("Arthos", "GUERREIRO");

        mockMvc.perform(post("/jogo/{id}/avancar/{direcao}", id, " "))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.erro").value("Informe a direção: esquerda ou direita."));
        mockMvc.perform(post("/jogo").contentType(MediaType.APPLICATION_JSON).content("{\"nomeHeroi\": \"A\\nB\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.tipo").value("AcaoInvalidaException"));
    }

    @Test
    void parametrosComTipoErradoDao400() throws Exception {
        mockMvc.perform(get("/jogo/abc"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.erro").value("Valor inválido para 'id': abc."));
        mockMvc.perform(get("/jogo").param("situacao", "GANHOU"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.tipo").value("AcaoInvalidaException"))
            .andExpect(jsonPath("$.erro").value("Situação inválida: GANHOU. Use EM_ANDAMENTO, VITORIA ou DERROTA."));
    }

    private long criarPartida(String nome, String classe) throws Exception {
        String json = mockMvc.perform(post("/jogo").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nomeHeroi\": \"" + nome + "\", \"classe\": \"" + classe + "\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    // Ataca até o cenário ficar limpo (o limite só evita um laço infinito se algo der errado)
    private void limparCenario(long id) throws Exception {
        for (int i = 0; i < 20 && jogoService.buscar(id).getInimigoAtual() != null; i++) {
            mockMvc.perform(post("/jogo/{id}/atacar", id)).andExpect(status().isOk());
        }
        assertThat(jogoService.buscar(id).getCenarioAtual().isLimpo()).isTrue();
        assertThat(jogoService.buscar(id).isEncerrada()).isFalse();
    }
}
