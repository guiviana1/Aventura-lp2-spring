package lp2.aventura.spring.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lp2.aventura.spring.arvore.ArvoreBinaria;
import lp2.aventura.spring.arvore.Direcao;
import lp2.aventura.spring.arvore.NoArvore;
import lp2.aventura.spring.exception.CaminhoInvalidoException;
import lp2.aventura.spring.model.cenario.Cenario;
import lp2.aventura.spring.model.inimigo.Inimigo;
import lp2.aventura.spring.model.missao.Missao;
import lp2.aventura.spring.model.personagem.Personagem;

// Estado de uma partida: herói, posição no mapa (árvore de decisão) e missões
public class Partida {
    private final long id;
    private final Personagem heroi;
    private final ArvoreBinaria<Cenario> mapa;
    private NoArvore<Cenario> noAtual;
    private final List<Missao> missoes;
    private final List<String> caminhoPercorrido = new ArrayList<>();
    private SituacaoPartida situacao = SituacaoPartida.EM_ANDAMENTO;
    private boolean descansouNoCenario = false;
    private List<String> ultimosEventos = new ArrayList<>();

    public Partida(long id, Personagem heroi, ArvoreBinaria<Cenario> mapa, List<Missao> missoes) {
        this.id = id;
        this.heroi = heroi;
        this.mapa = mapa;
        this.noAtual = mapa.getRaiz();
        this.missoes = new ArrayList<>(missoes);
        this.caminhoPercorrido.add(noAtual.getValor().getNome());
    }

    public Cenario getCenarioAtual() {
        return noAtual.getValor();
    }

    public Inimigo getInimigoAtual() {
        return getCenarioAtual().getInimigoAtual();
    }

    // "esquerda"/"direita" -> texto da escolha e cenário de destino
    public Map<String, String> getOpcoesDeCaminho() {
        Map<String, String> opcoes = new LinkedHashMap<>();
        for (Direcao direcao : Direcao.values()) {
            NoArvore<Cenario> filho = noAtual.filho(direcao);
            if (filho != null) {
                opcoes.put(direcao.rotulo(), filho.getEscolha() + " → " + filho.getValor().getNome());
            }
        }
        return opcoes;
    }

    public void avancar(Direcao direcao) {
        NoArvore<Cenario> proximo = noAtual.filho(direcao);
        if (proximo == null) {
            throw new CaminhoInvalidoException("Não há caminho à " + direcao.rotulo() + " a partir de "
                + getCenarioAtual().getNome() + ".");
        }
        noAtual = proximo;
        caminhoPercorrido.add(proximo.getValor().getNome());
        descansouNoCenario = false;
    }

    public Missao missaoDe(Inimigo inimigo) {
        return missoes.stream()
            .filter(missao -> missao.getAlvo().equals(inimigo))
            .findFirst()
            .orElse(null);
    }

    // O cenário de uma missão é aquele cujo chefe é o alvo dela (busca recursiva na árvore)
    public Cenario cenarioDa(Missao missao) {
        return mapa.buscar(cenario -> missao.getAlvo().equals(cenario.getChefe()))
            .map(NoArvore::getValor)
            .orElse(null);
    }

    // Missões dos cenários por onde o herói já passou (no máximo uma por nível da árvore)
    public List<Missao> getMissoesDoCaminho() {
        return missoes.stream()
            .filter(missao -> caminhoPercorrido.contains(cenarioDa(missao).getNome()))
            .toList();
    }

    // Pendente e fora da subárvore do cenário atual: não dá mais para fazer nesta partida
    public boolean isMissaoDeOutroCaminho(Missao missao) {
        return !missao.isConcluida()
            && mapa.buscar(noAtual, cenario -> missao.getAlvo().equals(cenario.getChefe())).isEmpty();
    }

    // Conta os inimigos mortos em todo o mapa
    public int getInimigosDerrotados() {
        return (int) mapa.preOrdem().stream()
            .flatMap(cenario -> cenario.getInimigos().stream())
            .filter(inimigo -> !inimigo.isVivo())
            .count();
    }

    public void marcarDescanso() {
        descansouNoCenario = true;
    }

    public void vencer() {
        situacao = SituacaoPartida.VITORIA;
    }

    public void perder() {
        situacao = SituacaoPartida.DERROTA;
    }

    public void registrarEventos(List<String> eventos) {
        ultimosEventos = new ArrayList<>(eventos);
    }

    // Nomes sem "get" para o Jackson não despejar a árvore inteira no JSON
    public ArvoreBinaria<Cenario> mapa() {
        return mapa;
    }

    public NoArvore<Cenario> noAtual() {
        return noAtual;
    }

    public long getId() {
        return id;
    }

    public Personagem getHeroi() {
        return heroi;
    }

    public List<Missao> getMissoes() {
        return new ArrayList<>(missoes);
    }

    public List<String> getCaminhoPercorrido() {
        return new ArrayList<>(caminhoPercorrido);
    }

    public SituacaoPartida getSituacao() {
        return situacao;
    }

    public boolean isEncerrada() {
        return situacao != SituacaoPartida.EM_ANDAMENTO;
    }

    public boolean isDescansouNoCenario() {
        return descansouNoCenario;
    }

    public List<String> getUltimosEventos() {
        return new ArrayList<>(ultimosEventos);
    }
}
