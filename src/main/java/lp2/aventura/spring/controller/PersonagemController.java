package lp2.aventura.spring.controller;

import java.util.List;
import lp2.aventura.spring.controller.dto.ItemResponse;
import lp2.aventura.spring.controller.dto.PersonagemResponse;
import lp2.aventura.spring.model.personagem.ClassePersonagem;
import lp2.aventura.spring.model.personagem.Personagem;
import lp2.aventura.spring.service.PersonagemService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Consulta dos heróis criados (pela API ou pelo terminal)
@RestController
@RequestMapping(value = "/personagens", produces = MediaType.APPLICATION_JSON_VALUE)
public class PersonagemController {
    private final PersonagemService personagemService;

    public PersonagemController(PersonagemService personagemService) {
        this.personagemService = personagemService;
    }

    // Filtros opcionais, ex.: /personagens?classe=MAGO&vivos=true
    @GetMapping
    public List<PersonagemResponse> listar(@RequestParam(required = false) String classe,
                                           @RequestParam(required = false) Boolean vivos) {
        ClassePersonagem filtroClasse = (classe == null || classe.isBlank()) ? null : ClassePersonagem.de(classe);
        return PersonagemResponse.listar(personagemService.filtrar(filtroClasse, vivos));
    }

    // Mais ouro primeiro; empate decidido pela vida
    @GetMapping("/ranking")
    public List<PersonagemResponse> ranking() {
        return PersonagemResponse.listar(personagemService.ranking());
    }

    @GetMapping("/{id}")
    public PersonagemResponse buscar(@PathVariable long id) {
        return PersonagemResponse.de(personagemService.buscar(id));
    }

    @GetMapping("/{id}/inventario")
    public List<ItemResponse> inventario(@PathVariable long id, @RequestParam(required = false) String tipo) {
        Personagem heroi = personagemService.buscar(id);
        return ItemResponse.listar(heroi, personagemService.inventarioPorTipo(heroi, tipo));
    }
}
