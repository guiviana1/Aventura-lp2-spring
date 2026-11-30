package lp2.aventura.spring.model.inimigo;

import java.util.List;
import lp2.aventura.spring.model.Combatente;

// Base dos inimigos; cada subclasse define seu jeito de atacar
public abstract class Inimigo implements Combatente {
    private final String nome;
    private final int vidaMaxima;
    private int vida;
    private int dano;

    protected Inimigo(String nome, int vida, int dano) {
        this.nome = nome;
        this.vidaMaxima = vida;
        this.vida = vida;
        this.dano = dano;
    }

    @Override
    public abstract List<String> atacar(Combatente alvo);

    // Golpe simples, reaproveitado pelas subclasses
    protected String golpear(Combatente alvo, int danoCausado) {
        alvo.receberDano(danoCausado);
        return nome + " atacou " + alvo.getNome() + ". Dano recebido: " + danoCausado;
    }

    protected int regenerar(int pontos) {
        int antes = vida;
        vida = Math.min(vidaMaxima, vida + pontos);
        return vida - antes;
    }

    protected void aumentarDano(int quantidade) {
        dano += quantidade;
    }

    @Override
    public void receberDano(int dano) {
        vida = Math.max(0, vida - dano);
    }

    @Override
    public boolean isVivo() {
        return vida > 0;
    }

    @Override
    public String getNome() {
        return nome;
    }

    @Override
    public int getVida() {
        return vida;
    }

    @Override
    public int getVidaMaxima() {
        return vidaMaxima;
    }

    public int getDano() {
        return dano;
    }

    public String getTipo() {
        return getClass().getSimpleName().toLowerCase();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Inimigo outro = (Inimigo) o;
        return nome.equals(outro.nome);
    }

    @Override
    public int hashCode() {
        return nome.hashCode();
    }
}
