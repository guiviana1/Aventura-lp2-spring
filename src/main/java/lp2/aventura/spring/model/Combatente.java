package lp2.aventura.spring.model;

import java.util.List;

// Tudo que pode lutar: heróis e inimigos atacam de jeitos diferentes (polimorfismo)
public interface Combatente {
    String getNome();

    int getVida();

    int getVidaMaxima();

    boolean isVivo();

    void receberDano(int dano);

    // Retorna os eventos narrados do ataque
    List<String> atacar(Combatente alvo);
}
