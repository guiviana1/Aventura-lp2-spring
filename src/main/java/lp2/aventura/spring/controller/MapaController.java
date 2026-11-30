package lp2.aventura.spring.controller;

import lp2.aventura.spring.controller.dto.MapaResponse;
import lp2.aventura.spring.service.MapaService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Estrutura da árvore de decisão (um mapa novo, sem partida)
@RestController
@RequestMapping(value = "/mapa", produces = MediaType.APPLICATION_JSON_VALUE)
public class MapaController {
    private final MapaService mapaService;

    public MapaController(MapaService mapaService) {
        this.mapaService = mapaService;
    }

    @GetMapping
    public MapaResponse estrutura() {
        return MapaResponse.de(mapaService.criarMapa());
    }
}
