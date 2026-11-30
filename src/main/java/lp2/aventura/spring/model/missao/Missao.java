package lp2.aventura.spring.model.missao;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import lp2.aventura.spring.model.inimigo.Inimigo;
import lp2.aventura.spring.model.item.Item;
import lp2.aventura.spring.model.personagem.Personagem;

public class Missao {
    private final String titulo;
    private final String descricao;
    private final Inimigo alvo;
    private final List<Item> recompensas;
    private final int ouroRecompensa;
    private EstadoMissao estado = EstadoMissao.PENDENTE;

    public Missao(String titulo, String descricao, Inimigo alvo, Item recompensa, int ouroRecompensa) {
        this(titulo, descricao, alvo, List.of(recompensa), ouroRecompensa);
    }

    // Missões maiores podem dar mais de um item
    public Missao(String titulo, String descricao, Inimigo alvo, List<Item> recompensas, int ouroRecompensa) {
        this.titulo = titulo;
        this.descricao = descricao;
        this.alvo = alvo;
        this.recompensas = new ArrayList<>(recompensas);
        this.ouroRecompensa = ouroRecompensa;
    }

    public List<String> concluir(Personagem personagem) {
        if (estado == EstadoMissao.CONCLUIDA) {
            return List.of();
        }
        estado = EstadoMissao.CONCLUIDA;
        personagem.adicionarOuro(ouroRecompensa);
        recompensas.forEach(personagem::adicionarItem);
        String itens = recompensas.stream()
            .map(Item::getNome)
            .collect(Collectors.joining(", "));
        return List.of(
            "Missão concluída: " + titulo,
            "Recompensa: " + ouroRecompensa + " moedas e " + itens);
    }

    public boolean isConcluida() {
        return estado == EstadoMissao.CONCLUIDA;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getDescricao() {
        return descricao;
    }

    public Inimigo getAlvo() {
        return alvo;
    }

    // Recompensa principal (a primeira da lista)
    public Item getRecompensa() {
        return recompensas.get(0);
    }

    public List<Item> getRecompensas() {
        return new ArrayList<>(recompensas);
    }

    public int getOuroRecompensa() {
        return ouroRecompensa;
    }

    public EstadoMissao getEstado() {
        return estado;
    }
}
