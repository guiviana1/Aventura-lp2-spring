package lp2.aventura.spring.controller.dto;

import java.util.List;
import lp2.aventura.spring.model.cenario.Cenario;

public record CenarioResponse(String nome, String descricao, boolean finalDaAventura, boolean limpo,
                              List<InimigoResponse> inimigos) {

    public static CenarioResponse de(Cenario cenario) {
        List<InimigoResponse> inimigos = cenario.getInimigos().stream()
            .map(InimigoResponse::de)
            .toList();
        return new CenarioResponse(cenario.getNome(), cenario.getDescricao(), cenario.isFinalDaAventura(),
            cenario.isLimpo(), inimigos);
    }
}
