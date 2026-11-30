package lp2.aventura.spring.model.personagem;

import lp2.aventura.spring.exception.AcaoInvalidaException;

public enum ClassePersonagem {
    GUERREIRO("Guerreiro", "Muita vida e golpes pesados. Habilidade: Golpe Furioso (custa vida)."),
    MAGO("Mago", "Pouca vida, mas magias poderosas. Habilidade: Bola de Fogo (custa mana).");

    private final String nome;
    private final String descricao;

    ClassePersonagem(String nome, String descricao) {
        this.nome = nome;
        this.descricao = descricao;
    }

    public String getNome() {
        return nome;
    }

    public String getDescricao() {
        return descricao;
    }

    // Aceita "guerreiro"/"mago" (ou "1"/"2"); vazio vira GUERREIRO
    public static ClassePersonagem de(String texto) {
        if (texto == null || texto.isBlank()) {
            return GUERREIRO;
        }
        return switch (texto.trim().toLowerCase()) {
            case "guerreiro", "1" -> GUERREIRO;
            case "mago", "2" -> MAGO;
            default -> throw new AcaoInvalidaException("Classe inválida: " + texto.trim() + ". Use GUERREIRO ou MAGO.");
        };
    }
}
