package lp2.aventura.spring.model.personagem;

import java.util.List;
import lp2.aventura.spring.model.Combatente;

// Muita vida e golpes físicos; a habilidade custa vida
public class Guerreiro extends Personagem {
    public static final int VIDA_MAXIMA = 120;
    public static final int DANO_BASE = 12;
    public static final int CUSTO_GOLPE_FURIOSO = 15;

    public Guerreiro(long id, String nome) {
        super(id, nome, VIDA_MAXIMA);
    }

    @Override
    public List<String> atacar(Combatente alvo) {
        int dano = DANO_BASE + getBonusArma();
        alvo.receberDano(dano);
        String arma = getArmaEquipada() == null ? "os punhos" : getArmaEquipada().getNome();
        return List.of(getNome() + " golpeou " + alvo.getNome() + " com " + arma + ". Dano causado: " + dano);
    }

    @Override
    public List<String> usarHabilidade(Combatente alvo) {
        sacrificarVida(CUSTO_GOLPE_FURIOSO);
        int dano = (DANO_BASE + getBonusArma()) * 2 + 5;
        alvo.receberDano(dano);
        return List.of(
            getNome() + " sacrifica " + CUSTO_GOLPE_FURIOSO + " de vida e entra em fúria!",
            getNome() + " desfere Golpe Furioso em " + alvo.getNome() + ". Dano causado: " + dano);
    }

    @Override
    public String getNomeHabilidade() {
        return "Golpe Furioso";
    }

    @Override
    public String getCustoHabilidade() {
        return "custa " + CUSTO_GOLPE_FURIOSO + " de vida";
    }

    @Override
    public ClassePersonagem getClasse() {
        return ClassePersonagem.GUERREIRO;
    }
}
