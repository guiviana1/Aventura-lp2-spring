package lp2.aventura.spring.controller.dto;

import java.util.List;
import lp2.aventura.spring.model.item.Item;
import lp2.aventura.spring.model.missao.EstadoMissao;
import lp2.aventura.spring.model.missao.Missao;

public record MissaoResponse(String titulo, String descricao, String alvo, EstadoMissao estado, int ouroRecompensa,
                             List<String> recompensas) {

    public static MissaoResponse de(Missao missao) {
        List<String> recompensas = missao.getRecompensas().stream()
            .map(Item::getNome)
            .toList();
        return new MissaoResponse(missao.getTitulo(), missao.getDescricao(), missao.getAlvo().getNome(),
            missao.getEstado(), missao.getOuroRecompensa(), recompensas);
    }

    public static List<MissaoResponse> listar(List<Missao> missoes) {
        return missoes.stream()
            .map(MissaoResponse::de)
            .toList();
    }
}
