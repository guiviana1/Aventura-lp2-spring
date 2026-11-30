package lp2.aventura.spring.model.inimigo;

import java.util.ArrayList;
import java.util.List;
import lp2.aventura.spring.model.Combatente;

// Regenera um pouco de vida antes de cada ataque
public class Troll extends Inimigo {
    private static final int REGENERACAO = 5;

    public Troll(String nome, int vida, int dano) {
        super(nome, vida, dano);
    }

    @Override
    public List<String> atacar(Combatente alvo) {
        List<String> eventos = new ArrayList<>();
        if (isVivo() && getVida() < getVidaMaxima()) {
            int recuperado = regenerar(REGENERACAO);
            eventos.add(getNome() + " regenera " + recuperado + " de vida (" + getVida() + "/" + getVidaMaxima() + ").");
        }
        eventos.add(golpear(alvo, getDano()));
        return eventos;
    }
}
