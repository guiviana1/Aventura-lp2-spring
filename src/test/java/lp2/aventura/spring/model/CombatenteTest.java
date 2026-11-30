package lp2.aventura.spring.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Random;
import lp2.aventura.spring.model.inimigo.Dragao;
import lp2.aventura.spring.model.inimigo.Esqueleto;
import lp2.aventura.spring.model.inimigo.Goblin;
import lp2.aventura.spring.model.inimigo.Lobo;
import lp2.aventura.spring.model.inimigo.Troll;
import lp2.aventura.spring.model.personagem.Guerreiro;
import lp2.aventura.spring.model.personagem.Mago;
import lp2.aventura.spring.model.personagem.Personagem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

// Polimorfismo: a mesma chamada atacar() se comporta diferente em cada classe
@DisplayName("Combatente (polimorfismo)")
class CombatenteTest {

    // Random que nunca sorteia o ataque duplo do Goblin
    private static final Random SEM_SORTE = new Random() {
        @Override
        public int nextInt(int limite) {
            return limite - 1;
        }
    };

    private int danoCausadoPor(Combatente atacante) {
        Combatente alvo = new Esqueleto("Boneco de Treino", 500, 0);
        atacante.atacar(alvo);
        return alvo.getVidaMaxima() - alvo.getVida();
    }

    @Test
    @DisplayName("Guerreiro e Mago, vistos como Combatente, causam danos diferentes")
    void heroisAtacamDiferente() {
        Combatente guerreiro = new Guerreiro(1, "Kael");
        Combatente mago = new Mago(2, "Lyra");

        assertThat(danoCausadoPor(guerreiro)).isEqualTo(Guerreiro.DANO_BASE);
        assertThat(danoCausadoPor(mago)).isEqualTo(Mago.DANO_BASE);
    }

    @Test
    @DisplayName("a habilidade especial também é polimórfica: uma custa vida, a outra mana")
    void habilidadesPolimorficas() {
        Personagem guerreiro = new Guerreiro(1, "Kael");
        Mago mago = new Mago(2, "Lyra");
        Combatente alvo = new Esqueleto("Boneco de Treino", 500, 0);

        for (Personagem heroi : List.of(guerreiro, mago)) {
            heroi.usarHabilidade(alvo);
        }

        assertThat(guerreiro.getVida()).isLessThan(guerreiro.getVidaMaxima());
        assertThat(mago.getVida()).isEqualTo(mago.getVidaMaxima());
        assertThat(mago.getMana()).isLessThan(mago.getManaMaxima());
    }

    @Test
    @DisplayName("uma lista de Combatente mistura heróis e inimigos e todos atacam o mesmo alvo")
    void listaDeCombatentes() {
        List<Combatente> combatentes = List.of(
            new Guerreiro(1, "Kael"),
            new Mago(2, "Lyra"),
            new Goblin("Goblin", 20, 5, SEM_SORTE),
            new Esqueleto("Esqueleto", 20, 6),
            new Lobo("Lobo", 20, 7),
            new Troll("Troll", 20, 8),
            new Dragao("Dragão", 20, 9));

        List<Integer> danos = combatentes.stream()
            .map(this::danoCausadoPor)
            .toList();

        assertThat(danos).containsExactly(12, 9, 5, 6, 7, 8, 9);
        assertThat(combatentes).allMatch(Combatente::isVivo);
    }
}
