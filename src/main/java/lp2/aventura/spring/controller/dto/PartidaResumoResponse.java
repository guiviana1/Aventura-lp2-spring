package lp2.aventura.spring.controller.dto;

import java.util.List;
import lp2.aventura.spring.model.Partida;
import lp2.aventura.spring.model.SituacaoPartida;
import lp2.aventura.spring.model.personagem.ClassePersonagem;
import lp2.aventura.spring.model.personagem.Personagem;

// Uma linha por partida em GET /jogo
public record PartidaResumoResponse(long id, String nomeHeroi, ClassePersonagem classe, int vida, int vidaMaxima,
                                    String nomeCenario, SituacaoPartida situacao) {

    public static PartidaResumoResponse de(Partida partida) {
        Personagem heroi = partida.getHeroi();
        return new PartidaResumoResponse(partida.getId(), heroi.getNome(), heroi.getClasse(), heroi.getVida(),
            heroi.getVidaMaxima(), partida.getCenarioAtual().getNome(), partida.getSituacao());
    }

    public static List<PartidaResumoResponse> listar(List<Partida> partidas) {
        return partidas.stream()
            .map(PartidaResumoResponse::de)
            .toList();
    }
}
