package lp2.aventura.spring.controller.dto;

import java.util.List;
import java.util.Map;
import lp2.aventura.spring.model.Partida;
import lp2.aventura.spring.model.SituacaoPartida;

// Estado completo da partida, sem despejar a árvore do mapa (ela fica em /jogo/{id}/mapa)
public record PartidaResponse(long id, SituacaoPartida situacao, boolean encerrada, PersonagemResponse heroi,
                              CenarioResponse cenarioAtual, InimigoResponse inimigoAtual,
                              Map<String, String> opcoesDeCaminho, List<String> caminhoPercorrido,
                              boolean descansouNoCenario, int inimigosDerrotados, List<MissaoResponse> missoes,
                              List<String> ultimosEventos) {

    public static PartidaResponse de(Partida partida) {
        // O terminal pode estar jogando a mesma partida: lê tudo de uma vez só
        synchronized (partida) {
            return new PartidaResponse(partida.getId(), partida.getSituacao(), partida.isEncerrada(),
                PersonagemResponse.de(partida.getHeroi()), CenarioResponse.de(partida.getCenarioAtual()),
                InimigoResponse.de(partida.getInimigoAtual()), partida.getOpcoesDeCaminho(),
                partida.getCaminhoPercorrido(), partida.isDescansouNoCenario(), partida.getInimigosDerrotados(),
                MissaoResponse.listar(partida.getMissoes()), partida.getUltimosEventos());
        }
    }
}
