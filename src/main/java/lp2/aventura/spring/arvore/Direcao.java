package lp2.aventura.spring.arvore;

import lp2.aventura.spring.exception.CaminhoInvalidoException;

public enum Direcao {
    ESQUERDA,
    DIREITA;

    // Aceita "esquerda"/"direita", "e"/"d" ou "1"/"2", sem diferenciar maiúsculas
    public static Direcao de(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new CaminhoInvalidoException("Informe a direção: esquerda ou direita.");
        }
        return switch (texto.trim().toLowerCase()) {
            case "esquerda", "e", "1" -> ESQUERDA;
            case "direita", "d", "2" -> DIREITA;
            default -> throw new CaminhoInvalidoException("Direção inválida: " + texto.trim() + ". Use esquerda ou direita.");
        };
    }

    public String rotulo() {
        return name().toLowerCase();
    }
}
