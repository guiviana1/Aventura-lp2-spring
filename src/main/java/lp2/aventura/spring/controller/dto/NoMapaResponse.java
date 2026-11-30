package lp2.aventura.spring.controller.dto;

import java.util.List;
import lp2.aventura.spring.arvore.NoArvore;
import lp2.aventura.spring.model.cenario.Cenario;

// Um nó da árvore de decisão; "escolha" é o texto do caminho que leva até ele (null na raiz)
public record NoMapaResponse(String nome, String descricao, String escolha, boolean finalDaAventura,
                             boolean visitado, boolean atual, NoMapaResponse esquerda, NoMapaResponse direita) {

    // Recursivo: converte o nó e depois as subárvores esquerda e direita (folha -> filhos null)
    public static NoMapaResponse de(NoArvore<Cenario> no, List<String> visitados, NoArvore<Cenario> noAtual) {
        if (no == null) {
            return null;
        }
        Cenario cenario = no.getValor();
        return new NoMapaResponse(cenario.getNome(), cenario.getDescricao(), no.getEscolha(),
            cenario.isFinalDaAventura(), visitados.contains(cenario.getNome()), no == noAtual,
            de(no.getEsquerda(), visitados, noAtual), de(no.getDireita(), visitados, noAtual));
    }
}
