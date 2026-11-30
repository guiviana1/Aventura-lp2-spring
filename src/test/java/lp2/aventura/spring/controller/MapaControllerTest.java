package lp2.aventura.spring.controller;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

// Estrutura da árvore de decisão em GET /mapa
@SpringBootTest(properties = "aventura.cli.enabled=false")
@AutoConfigureMockMvc
class MapaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void mostraAEstruturaDaArvore() throws Exception {
        mockMvc.perform(get("/mapa"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.altura").value(3))
            .andExpect(jsonPath("$.tamanho").value(7))
            .andExpect(jsonPath("$.finais", contains("Cripta Esquecida", "Torre do Feiticeiro",
                "Covil do Dragão", "Mina Abandonada")))
            .andExpect(jsonPath("$.raiz.nome").value("Floresta Sombria"))
            .andExpect(jsonPath("$.raiz.escolha").doesNotExist())
            .andExpect(jsonPath("$.raiz.visitado").value(false))
            .andExpect(jsonPath("$.raiz.esquerda.nome").value("Pântano Nebuloso"))
            .andExpect(jsonPath("$.raiz.esquerda.escolha").value("Seguir a trilha do rio"))
            .andExpect(jsonPath("$.raiz.direita.nome").value("Caverna de Cristal"))
            .andExpect(jsonPath("$.raiz.direita.escolha").value("Subir a encosta rochosa"))
            .andExpect(jsonPath("$.raiz.direita.esquerda.nome").value("Covil do Dragão"))
            .andExpect(jsonPath("$.raiz.direita.esquerda.finalDaAventura").value(true))
            .andExpect(jsonPath("$.raiz.direita.esquerda.esquerda").doesNotExist());
    }
}
