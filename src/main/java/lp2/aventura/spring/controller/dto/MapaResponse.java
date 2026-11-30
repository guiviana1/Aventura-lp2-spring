package lp2.aventura.spring.controller.dto;

import java.util.List;
import lp2.aventura.spring.arvore.ArvoreBinaria;
import lp2.aventura.spring.arvore.NoArvore;
import lp2.aventura.spring.model.Partida;
import lp2.aventura.spring.model.cenario.Cenario;

// Estrutura do mapa: medidas da árvore, os finais possíveis e os nós aninhados a partir da raiz
public record MapaResponse(int altura, int tamanho, List<String> finais, NoMapaResponse raiz) {

    // Mapa genérico (GET /mapa): nenhum nó visitado
    public static MapaResponse de(ArvoreBinaria<Cenario> mapa) {
        return de(mapa, List.of(), null);
    }

    // Mapa de uma partida: marca o caminho percorrido e onde o herói está agora
    public static MapaResponse de(Partida partida) {
        synchronized (partida) {
            return de(partida.mapa(), partida.getCaminhoPercorrido(), partida.noAtual());
        }
    }

    private static MapaResponse de(ArvoreBinaria<Cenario> mapa, List<String> visitados, NoArvore<Cenario> noAtual) {
        List<String> finais = mapa.folhas().stream()
            .map(Cenario::getNome)
            .toList();
        return new MapaResponse(mapa.altura(), mapa.tamanho(), finais,
            NoMapaResponse.de(mapa.getRaiz(), visitados, noAtual));
    }
}
