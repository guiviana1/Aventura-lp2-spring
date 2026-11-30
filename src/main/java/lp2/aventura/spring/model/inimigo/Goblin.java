package lp2.aventura.spring.model.inimigo;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import lp2.aventura.spring.model.Combatente;

// Rápido: 30% de chance de atacar duas vezes
public class Goblin extends Inimigo {
    private final Random sorteio;

    public Goblin(String nome, int vida, int dano) {
        this(nome, vida, dano, new Random());
    }

    public Goblin(String nome, int vida, int dano, Random sorteio) {
        super(nome, vida, dano);
        this.sorteio = sorteio;
    }

    @Override
    public List<String> atacar(Combatente alvo) {
        List<String> eventos = new ArrayList<>();
        eventos.add(golpear(alvo, getDano()));
        if (sorteio.nextInt(100) < 30 && alvo.isVivo()) {
            eventos.add(getNome() + " foi rápido e atacou de novo!");
            eventos.add(golpear(alvo, getDano()));
        }
        return eventos;
    }
}
