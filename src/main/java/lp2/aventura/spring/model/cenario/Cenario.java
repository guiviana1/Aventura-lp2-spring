package lp2.aventura.spring.model.cenario;

import java.util.ArrayList;
import java.util.List;
import lp2.aventura.spring.model.inimigo.Inimigo;

// Um lugar do mapa (nó da árvore de decisão) com seus inimigos
public class Cenario {
    private final String nome;
    private final String descricao;
    private final List<Inimigo> inimigos;
    private final boolean finalDaAventura;

    public Cenario(String nome, String descricao, List<Inimigo> inimigos, boolean finalDaAventura) {
        this.nome = nome;
        this.descricao = descricao;
        this.inimigos = new ArrayList<>(inimigos);
        this.finalDaAventura = finalDaAventura;
    }

    // Primeiro inimigo ainda de pé (ou null se o cenário está limpo)
    public Inimigo getInimigoAtual() {
        return inimigos.stream()
            .filter(Inimigo::isVivo)
            .findFirst()
            .orElse(null);
    }

    public List<Inimigo> getInimigosVivos() {
        return inimigos.stream()
            .filter(Inimigo::isVivo)
            .toList();
    }

    public boolean isLimpo() {
        return inimigos.stream().noneMatch(Inimigo::isVivo);
    }

    // O chefe é sempre o último inimigo do cenário
    public Inimigo getChefe() {
        if (inimigos.isEmpty()) {
            return null;
        }
        return inimigos.get(inimigos.size() - 1);
    }

    public List<Inimigo> getInimigos() {
        return new ArrayList<>(inimigos);
    }

    public String getNome() {
        return nome;
    }

    public String getDescricao() {
        return descricao;
    }

    public boolean isFinalDaAventura() {
        return finalDaAventura;
    }

    @Override
    public String toString() {
        return nome;
    }
}
