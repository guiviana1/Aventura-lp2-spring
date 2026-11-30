package lp2.aventura.spring.model.inimigo;

import java.util.ArrayList;
import java.util.List;
import lp2.aventura.spring.model.Combatente;

// A cada 2 ataques, cospe fogo com dano extra
public class Dragao extends Inimigo {
    private static final int DANO_EXTRA_SOPRO = 10;
    private int ataquesRealizados = 0;

    public Dragao(String nome, int vida, int dano) {
        super(nome, vida, dano);
    }

    @Override
    public List<String> atacar(Combatente alvo) {
        ataquesRealizados++;
        if (ataquesRealizados % 2 == 0) {
            List<String> eventos = new ArrayList<>();
            eventos.add(getNome() + " enche os pulmões... Sopro de Fogo!");
            eventos.add(golpear(alvo, getDano() + DANO_EXTRA_SOPRO));
            return eventos;
        }
        return List.of(golpear(alvo, getDano()));
    }
}
