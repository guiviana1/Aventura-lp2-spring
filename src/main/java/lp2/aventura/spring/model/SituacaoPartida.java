package lp2.aventura.spring.model;

import lp2.aventura.spring.exception.AcaoInvalidaException;

public enum SituacaoPartida {
    EM_ANDAMENTO,
    VITORIA,
    DERROTA;

    // Converte o texto de ?situacao= sem diferenciar maiúsculas; vazio = sem filtro (null)
    public static SituacaoPartida de(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        for (SituacaoPartida situacao : values()) {
            if (situacao.name().equalsIgnoreCase(texto.trim())) {
                return situacao;
            }
        }
        throw new AcaoInvalidaException("Situação inválida: " + texto.trim() + ". Use EM_ANDAMENTO, VITORIA ou DERROTA.");
    }
}
