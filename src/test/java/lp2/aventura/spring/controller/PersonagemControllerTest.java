package lp2.aventura.spring.controller;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import lp2.aventura.spring.model.personagem.ClassePersonagem;
import lp2.aventura.spring.model.personagem.Personagem;
import lp2.aventura.spring.service.PersonagemService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

// Consulta de personagens: filtros, ranking e erros
@SpringBootTest(properties = "aventura.cli.enabled=false")
@AutoConfigureMockMvc
class PersonagemControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PersonagemService personagemService;

    @Test
    void buscaPersonagemPorId() throws Exception {
        Personagem mago = personagemService.criarHeroi("Lyra", ClassePersonagem.MAGO);

        mockMvc.perform(get("/personagens/{id}", mago.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.nome").value("Lyra"))
            .andExpect(jsonPath("$.classe").value("MAGO"))
            .andExpect(jsonPath("$.mana").value(50))
            .andExpect(jsonPath("$.vivo").value(true))
            .andExpect(jsonPath("$.inventario", hasSize(3)))
            .andExpect(jsonPath("$.valorInventario").value(50));
    }

    @Test
    void filtraPorClasse() throws Exception {
        Personagem mago = personagemService.criarHeroi("Lyra", ClassePersonagem.MAGO);
        Personagem guerreiro = personagemService.criarHeroi("Arthos", ClassePersonagem.GUERREIRO);

        mockMvc.perform(get("/personagens").param("classe", "MAGO"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].classe", everyItem(is("MAGO"))))
            .andExpect(jsonPath("$[*].id", hasItem((int) mago.getId())))
            .andExpect(jsonPath("$[*].id", not(hasItem((int) guerreiro.getId()))));
        mockMvc.perform(get("/personagens"))
            .andExpect(jsonPath("$[*].id", hasItem((int) mago.getId())))
            .andExpect(jsonPath("$[*].id", hasItem((int) guerreiro.getId())));
    }

    @Test
    void filtraPorVivos() throws Exception {
        Personagem vivo = personagemService.criarHeroi("Vivo", ClassePersonagem.GUERREIRO);
        Personagem caido = personagemService.criarHeroi("Caido", ClassePersonagem.GUERREIRO);
        caido.receberDano(1000);

        mockMvc.perform(get("/personagens").param("vivos", "true"))
            .andExpect(jsonPath("$[*].vivo", everyItem(is(true))))
            .andExpect(jsonPath("$[*].id", hasItem((int) vivo.getId())))
            .andExpect(jsonPath("$[*].id", not(hasItem((int) caido.getId()))));
        mockMvc.perform(get("/personagens").param("vivos", "false").param("classe", "guerreiro"))
            .andExpect(jsonPath("$[*].vivo", everyItem(is(false))))
            .andExpect(jsonPath("$[*].id", hasItem((int) caido.getId())));
    }

    @Test
    void rankingPorOuro() throws Exception {
        Personagem rico = personagemService.criarHeroi("Rico", ClassePersonagem.MAGO);
        rico.adicionarOuro(1_000_000);

        mockMvc.perform(get("/personagens/ranking"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(rico.getId()))
            .andExpect(jsonPath("$[0].ouro").value(1_000_000));
    }

    @Test
    void inventarioDoPersonagemFiltrado() throws Exception {
        Personagem guerreiro = personagemService.criarHeroi("Arthos", ClassePersonagem.GUERREIRO);

        mockMvc.perform(get("/personagens/{id}/inventario", guerreiro.getId()).param("tipo", "arma"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].nome").value("Espada Curta"))
            .andExpect(jsonPath("$[0].posicao").value(1));
        mockMvc.perform(get("/personagens/{id}/inventario", guerreiro.getId()).param("tipo", "reliquia"))
            .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void personagemInexistenteDa404() throws Exception {
        mockMvc.perform(get("/personagens/{id}", 999_999))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.erro").value("Personagem 999999 não encontrado."))
            .andExpect(jsonPath("$.tipo").value("PersonagemNaoEncontradoException"));
        mockMvc.perform(get("/personagens/{id}/inventario", 999_999))
            .andExpect(status().isNotFound());
    }

    @Test
    void classeInvalidaNoFiltroDa400() throws Exception {
        mockMvc.perform(get("/personagens").param("classe", "PALADINO"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.tipo").value("AcaoInvalidaException"));
    }
}
