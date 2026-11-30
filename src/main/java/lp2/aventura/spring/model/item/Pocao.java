package lp2.aventura.spring.model.item;

import lp2.aventura.spring.exception.AcaoInvalidaException;
import lp2.aventura.spring.model.personagem.Personagem;

public class Pocao extends Item implements Usavel {
    private final int cura;

    public Pocao(String nome, int valor, int cura) {
        super(nome, valor);
        this.cura = cura;
    }

    public int getCura() {
        return cura;
    }

    @Override
    public String usar(Personagem personagem) {
        if (personagem.isVidaCheia()) {
            throw new AcaoInvalidaException(personagem.getNome() + " já está com a vida cheia.");
        }
        int recuperado = personagem.curar(cura);
        return personagem.getNome() + " usou " + getNome() + " e recuperou " + recuperado + " de vida ("
            + personagem.getVida() + "/" + personagem.getVidaMaxima() + ").";
    }

    @Override
    public String getDescricao() {
        return getNome() + " (poção, cura " + cura + ")";
    }
}
