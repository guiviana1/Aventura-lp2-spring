package lp2.aventura.spring.model.inimigo;

import java.util.ArrayList;
import java.util.List;
import lp2.aventura.spring.model.Combatente;

// Fúria: fica mais forte a cada ataque
public class Lobo extends Inimigo {
    private static final int AUMENTO_FURIA = 2;

    public Lobo(String nome, int vida, int dano) {
        super(nome, vida, dano);
    }

    @Override
    public List<String> atacar(Combatente alvo) {
        List<String> eventos = new ArrayList<>();
        eventos.add(golpear(alvo, getDano()));
        aumentarDano(AUMENTO_FURIA);
        eventos.add(getNome() + " uiva em fúria! Próximo ataque causa " + getDano() + " de dano.");
        return eventos;
    }
}
