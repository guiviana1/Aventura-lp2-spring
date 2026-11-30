package lp2.aventura.spring.controller.dto;

import lp2.aventura.spring.model.personagem.ClassePersonagem;

// Corpo de POST /jogo, ex.: {"nomeHeroi": "Kael", "classe": "MAGO"} (os dois campos são opcionais)
public record NovaPartidaRequest(String nomeHeroi, String classe) {

    // Texto livre -> enum; classe inválida vira AcaoInvalidaException (400)
    public ClassePersonagem classePersonagem() {
        return ClassePersonagem.de(classe);
    }
}
