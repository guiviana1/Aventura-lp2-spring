package lp2.aventura.spring.model.personagem;

import java.util.ArrayList;
import java.util.List;
import lp2.aventura.spring.exception.ManaInsuficienteException;
import lp2.aventura.spring.model.Combatente;

// Pouca vida, magias fortes; a habilidade custa mana
public class Mago extends Personagem {
    public static final int VIDA_MAXIMA = 85;
    public static final int MANA_MAXIMA = 50;
    public static final int DANO_BASE = 9;
    public static final int REGENERACAO_MANA = 5;
    public static final int CUSTO_BOLA_DE_FOGO = 20;
    public static final int DANO_BOLA_DE_FOGO = 35;
    public static final int MANA_DESCANSO = 20;

    private int mana = MANA_MAXIMA;

    public Mago(long id, String nome) {
        super(id, nome, VIDA_MAXIMA);
    }

    @Override
    public List<String> atacar(Combatente alvo) {
        // Magos aproveitam só metade do bônus de armas
        int dano = DANO_BASE + getBonusArma() / 2;
        alvo.receberDano(dano);
        List<String> eventos = new ArrayList<>();
        eventos.add(getNome() + " lançou Rajada Arcana em " + alvo.getNome() + ". Dano causado: " + dano);
        int antes = mana;
        mana = Math.min(MANA_MAXIMA, mana + REGENERACAO_MANA);
        if (mana > antes) {
            eventos.add(getNome() + " recuperou " + (mana - antes) + " de mana (" + mana + "/" + MANA_MAXIMA + ").");
        }
        return eventos;
    }

    @Override
    public List<String> usarHabilidade(Combatente alvo) {
        if (mana < CUSTO_BOLA_DE_FOGO) {
            throw new ManaInsuficienteException("Mana insuficiente para Bola de Fogo: precisa de "
                + CUSTO_BOLA_DE_FOGO + ", tem " + mana + ". Ataques normais recuperam mana.");
        }
        mana -= CUSTO_BOLA_DE_FOGO;
        int dano = DANO_BOLA_DE_FOGO + getBonusArma();
        alvo.receberDano(dano);
        return List.of(
            getNome() + " conjura Bola de Fogo em " + alvo.getNome() + "! Dano causado: " + dano,
            "Mana restante: " + mana + "/" + MANA_MAXIMA);
    }

    // Devolve quanto de mana foi realmente recuperado (ex.: ao descansar)
    public int recuperarMana(int pontos) {
        int antes = mana;
        mana = Math.min(MANA_MAXIMA, mana + Math.max(0, pontos));
        return mana - antes;
    }

    // Além da vida, o descanso devolve mana
    @Override
    public List<String> descansar(int cura) {
        List<String> eventos = super.descansar(cura);
        int recuperada = recuperarMana(MANA_DESCANSO);
        if (recuperada > 0) {
            eventos.add("Recuperou " + recuperada + " de mana (" + mana + "/" + MANA_MAXIMA + ").");
        }
        return eventos;
    }

    @Override
    public String getNomeHabilidade() {
        return "Bola de Fogo";
    }

    @Override
    public String getCustoHabilidade() {
        return "custa " + CUSTO_BOLA_DE_FOGO + " de mana, você tem " + mana;
    }

    @Override
    public ClassePersonagem getClasse() {
        return ClassePersonagem.MAGO;
    }

    public int getMana() {
        return mana;
    }

    public int getManaMaxima() {
        return MANA_MAXIMA;
    }
}
