package lp2.aventura.spring.controller;

import java.net.URI;
import java.util.List;
import lp2.aventura.spring.arvore.Direcao;
import lp2.aventura.spring.controller.dto.CenarioResponse;
import lp2.aventura.spring.controller.dto.ItemResponse;
import lp2.aventura.spring.controller.dto.MapaResponse;
import lp2.aventura.spring.controller.dto.MissaoResponse;
import lp2.aventura.spring.controller.dto.NovaPartidaRequest;
import lp2.aventura.spring.controller.dto.PartidaResponse;
import lp2.aventura.spring.controller.dto.PartidaResumoResponse;
import lp2.aventura.spring.model.Partida;
import lp2.aventura.spring.model.SituacaoPartida;
import lp2.aventura.spring.model.personagem.Personagem;
import lp2.aventura.spring.service.JogoService;
import lp2.aventura.spring.service.PersonagemService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Rotas REST do jogo: criar partidas, consultar o estado e jogar turno a turno
@RestController
@RequestMapping(value = "/jogo", produces = MediaType.APPLICATION_JSON_VALUE)
public class JogoController {
    private final JogoService jogoService;
    private final PersonagemService personagemService;

    public JogoController(JogoService jogoService, PersonagemService personagemService) {
        this.jogoService = jogoService;
        this.personagemService = personagemService;
    }

    @PostMapping
    public ResponseEntity<PartidaResponse> criar(@RequestBody(required = false) NovaPartidaRequest request) {
        NovaPartidaRequest dados = request == null ? new NovaPartidaRequest(null, null) : request;
        Partida partida = jogoService.criarPartida(dados.nomeHeroi(), dados.classePersonagem());
        return ResponseEntity.created(URI.create("/jogo/" + partida.getId())).body(PartidaResponse.de(partida));
    }

    // Sem ?situacao= devolve todas; aceita maiúsculas ou minúsculas (ex.: vitoria)
    @GetMapping
    public List<PartidaResumoResponse> listar(@RequestParam(required = false) String situacao) {
        return PartidaResumoResponse.listar(jogoService.listarPartidas(SituacaoPartida.de(situacao)));
    }

    @GetMapping("/{id}")
    public PartidaResponse status(@PathVariable long id) {
        return PartidaResponse.de(jogoService.buscar(id));
    }

    // ?tipo=arma|pocao|reliquia filtra o inventário
    @GetMapping("/{id}/inventario")
    public List<ItemResponse> inventario(@PathVariable long id, @RequestParam(required = false) String tipo) {
        Personagem heroi = jogoService.buscar(id).getHeroi();
        return ItemResponse.listar(heroi, personagemService.inventarioPorTipo(heroi, tipo));
    }

    @GetMapping("/{id}/missoes")
    public List<MissaoResponse> missoes(@PathVariable long id) {
        return MissaoResponse.listar(jogoService.buscar(id).getMissoes());
    }

    @GetMapping("/{id}/cenario")
    public CenarioResponse cenario(@PathVariable long id) {
        return CenarioResponse.de(jogoService.buscar(id).getCenarioAtual());
    }

    @GetMapping("/{id}/mapa")
    public MapaResponse mapa(@PathVariable long id) {
        return MapaResponse.de(jogoService.buscar(id));
    }

    @PostMapping("/{id}/atacar")
    public PartidaResponse atacar(@PathVariable long id) {
        return PartidaResponse.de(jogoService.atacar(id));
    }

    @PostMapping("/{id}/habilidade")
    public PartidaResponse usarHabilidade(@PathVariable long id) {
        return PartidaResponse.de(jogoService.usarHabilidade(id));
    }

    // Recuperar vida bebendo a primeira poção do inventário
    @PostMapping("/{id}/curar")
    public PartidaResponse curar(@PathVariable long id) {
        return PartidaResponse.de(jogoService.curar(id));
    }

    @PostMapping("/{id}/descansar")
    public PartidaResponse descansar(@PathVariable long id) {
        return PartidaResponse.de(jogoService.descansar(id));
    }

    @PostMapping("/{id}/usar-item/{posicao}")
    public PartidaResponse usarItem(@PathVariable long id, @PathVariable int posicao) {
        return PartidaResponse.de(jogoService.usarItem(id, posicao));
    }

    @PostMapping("/{id}/equipar/{posicao}")
    public PartidaResponse equipar(@PathVariable long id, @PathVariable int posicao) {
        return PartidaResponse.de(jogoService.equipar(id, posicao));
    }

    // {direcao}: esquerda/direita (também aceita e/d ou 1/2)
    @PostMapping("/{id}/avancar/{direcao}")
    public PartidaResponse avancar(@PathVariable long id, @PathVariable String direcao) {
        return PartidaResponse.de(jogoService.avancar(id, Direcao.de(direcao)));
    }
}
