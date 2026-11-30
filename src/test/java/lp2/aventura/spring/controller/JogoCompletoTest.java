package lp2.aventura.spring.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.Comparator;
import java.util.List;
import lp2.aventura.spring.model.Partida;
import lp2.aventura.spring.model.SituacaoPartida;
import lp2.aventura.spring.model.item.Arma;
import lp2.aventura.spring.model.item.Item;
import lp2.aventura.spring.model.personagem.Mago;
import lp2.aventura.spring.model.personagem.Personagem;
import lp2.aventura.spring.service.JogoService;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

// Joga uma aventura inteira só pela API, do vilarejo até um dos finais
@SpringBootTest(properties = "aventura.cli.enabled=false")
@AutoConfigureMockMvc
class JogoCompletoTest {
    private static final int LIMITE_DE_ACOES = 200;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JogoService jogoService;

    @ParameterizedTest
    @CsvSource({
        "GUERREIRO, esquerda, esquerda, Cripta Esquecida",
        "GUERREIRO, direita, direita, Mina Abandonada",
        "MAGO, esquerda, direita, Torre do Feiticeiro",
        "MAGO, direita, esquerda, Covil do Dragão"
    })
    void jogaAteAVitoria(String classe, String primeira, String segunda, String finalEsperado) throws Exception {
        long id = criarPartida(classe);
        List<String> direcoes = List.of(primeira, segunda);
        int nivel = 0;

        for (int acao = 0; acao < LIMITE_DE_ACOES && !jogoService.buscar(id).isEncerrada(); acao++) {
            Partida partida = jogoService.buscar(id);
            Personagem heroi = partida.getHeroi();
            if (partida.getInimigoAtual() != null) {
                lutar(id, heroi);
            } else {
                equiparMelhorArma(id, heroi);
                if (!partida.isDescansouNoCenario()) {
                    acao(id, "descansar");
                }
                acao(id, "avancar/" + direcoes.get(nivel++));
            }
        }

        mockMvc.perform(get("/jogo/{id}", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.situacao").value("VITORIA"))
            .andExpect(jsonPath("$.cenarioAtual.nome").value(finalEsperado))
            .andExpect(jsonPath("$.caminhoPercorrido.length()").value(3));
        assertThat(jogoService.buscar(id).getSituacao()).isEqualTo(SituacaoPartida.VITORIA);
        assertThat(jogoService.buscar(id).getUltimosEventos()).contains("=== VITÓRIA ===");
    }

    // Cura com vida baixa, usa a habilidade quando pode e senão ataca
    private void lutar(long id, Personagem heroi) throws Exception {
        boolean vidaBaixa = heroi.getVida() <= heroi.getVidaMaxima() * 0.4;
        if (vidaBaixa && !heroi.getPocoes().isEmpty()) {
            acao(id, "curar");
        } else if (podeUsarHabilidade(heroi)) {
            acao(id, "habilidade");
        } else {
            acao(id, "atacar");
        }
    }

    private boolean podeUsarHabilidade(Personagem heroi) {
        if (heroi instanceof Mago mago) {
            return mago.getMana() >= Mago.CUSTO_BOLA_DE_FOGO;
        }
        return heroi.getVida() > heroi.getVidaMaxima() / 2;
    }

    private void equiparMelhorArma(long id, Personagem heroi) throws Exception {
        List<Item> itens = heroi.getItens();
        Arma melhor = heroi.itensDoTipo(Arma.class).stream()
            .max(Comparator.comparingInt(Arma::getBonusDano))
            .orElseThrow();
        if (melhor != heroi.getArmaEquipada()) {
            acao(id, "equipar/" + (itens.indexOf(melhor) + 1));
        }
    }

    private void acao(long id, String rota) throws Exception {
        mockMvc.perform(post("/jogo/" + id + "/" + rota)).andExpect(status().isOk());
    }

    private long criarPartida(String classe) throws Exception {
        String json = mockMvc.perform(post("/jogo").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nomeHeroi\": \"Aventureiro\", \"classe\": \"" + classe + "\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }
}
