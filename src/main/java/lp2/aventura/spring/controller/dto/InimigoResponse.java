package lp2.aventura.spring.controller.dto;

import lp2.aventura.spring.model.inimigo.Inimigo;

public record InimigoResponse(String nome, String tipo, int vida, int vidaMaxima, int dano, boolean vivo) {

    public static InimigoResponse de(Inimigo inimigo) {
        if (inimigo == null) {
            return null;
        }
        return new InimigoResponse(inimigo.getNome(), inimigo.getTipo(), inimigo.getVida(), inimigo.getVidaMaxima(),
            inimigo.getDano(), inimigo.isVivo());
    }
}
