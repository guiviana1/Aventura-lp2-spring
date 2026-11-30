package lp2.aventura.spring.model.inimigo;

import java.util.ArrayList;
import java.util.List;
import lp2.aventura.spring.model.Combatente;

// A cada 3 ataques, um golpe pesado com dano dobrado
public class Esqueleto extends Inimigo {
    private int ataquesRealizados = 0;

    public Esqueleto(String nome, int vida, int dano) {
        super(nome, vida, dano);
    }

    @Override
    public List<String> atacar(Combatente alvo) {
        List<String> eventos = new ArrayList<>();
        ataquesRealizados++;
        int danoFinal = getDano();
        if (ataquesRealizados % 3 == 0) {
            danoFinal = getDano() * 2;
            eventos.add(getNome() + " prepara um golpe pesado!");
        }
        eventos.add(golpear(alvo, danoFinal));
        return eventos;
    }
}
