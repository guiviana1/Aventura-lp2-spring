package lp2.aventura.spring.arvore;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

// Árvore binária de decisão: cada nó tem no máximo duas escolhas
public class ArvoreBinaria<T> {
    private NoArvore<T> raiz;

    public NoArvore<T> definirRaiz(T valor) {
        raiz = new NoArvore<>(valor, null);
        return raiz;
    }

    public NoArvore<T> inserirEsquerda(NoArvore<T> pai, String escolha, T valor) {
        validarPai(pai, Direcao.ESQUERDA);
        NoArvore<T> filho = new NoArvore<>(valor, escolha);
        pai.definirEsquerda(filho);
        return filho;
    }

    public NoArvore<T> inserirDireita(NoArvore<T> pai, String escolha, T valor) {
        validarPai(pai, Direcao.DIREITA);
        NoArvore<T> filho = new NoArvore<>(valor, escolha);
        pai.definirDireita(filho);
        return filho;
    }

    public NoArvore<T> getRaiz() {
        return raiz;
    }

    public boolean isVazia() {
        return raiz == null;
    }

    public int altura() {
        return altura(raiz);
    }

    // Altura = 1 (o próprio nó) + a maior altura entre as duas subárvores
    private int altura(NoArvore<T> no) {
        if (no == null) {
            return 0;
        }
        int alturaEsquerda = altura(no.getEsquerda());
        int alturaDireita = altura(no.getDireita());
        return 1 + Math.max(alturaEsquerda, alturaDireita);
    }

    public int tamanho() {
        return tamanho(raiz);
    }

    // Tamanho = 1 (o próprio nó) + nós da esquerda + nós da direita
    private int tamanho(NoArvore<T> no) {
        if (no == null) {
            return 0;
        }
        return 1 + tamanho(no.getEsquerda()) + tamanho(no.getDireita());
    }

    public List<T> preOrdem() {
        List<T> valores = new ArrayList<>();
        preOrdem(raiz, valores);
        return valores;
    }

    // Visita o nó, depois a subárvore esquerda, depois a direita
    private void preOrdem(NoArvore<T> no, List<T> valores) {
        if (no == null) {
            return;
        }
        valores.add(no.getValor());
        preOrdem(no.getEsquerda(), valores);
        preOrdem(no.getDireita(), valores);
    }

    public List<T> folhas() {
        List<T> valores = new ArrayList<>();
        folhas(raiz, valores);
        return valores;
    }

    // Folhas são os nós sem filhos (os finais da aventura)
    private void folhas(NoArvore<T> no, List<T> valores) {
        if (no == null) {
            return;
        }
        if (no.isFolha()) {
            valores.add(no.getValor());
            return;
        }
        folhas(no.getEsquerda(), valores);
        folhas(no.getDireita(), valores);
    }

    public Optional<NoArvore<T>> buscar(Predicate<T> criterio) {
        return buscar(raiz, criterio);
    }

    // Busca só na subárvore que começa em "inicio" (ex.: os cenários ainda alcançáveis)
    public Optional<NoArvore<T>> buscar(NoArvore<T> inicio, Predicate<T> criterio) {
        return Optional.ofNullable(buscarRecursivo(inicio, criterio));
    }

    // Procura primeiro no nó atual, depois à esquerda e por fim à direita
    private NoArvore<T> buscarRecursivo(NoArvore<T> no, Predicate<T> criterio) {
        if (no == null) {
            return null;
        }
        if (criterio.test(no.getValor())) {
            return no;
        }
        NoArvore<T> encontrado = buscarRecursivo(no.getEsquerda(), criterio);
        if (encontrado != null) {
            return encontrado;
        }
        return buscarRecursivo(no.getDireita(), criterio);
    }

    // O pai precisa existir e o lado escolhido precisa estar livre (não sobrescreve caminhos)
    private void validarPai(NoArvore<T> pai, Direcao lado) {
        if (pai == null) {
            throw new IllegalArgumentException("O nó pai não pode ser nulo.");
        }
        if (pai.filho(lado) != null) {
            throw new IllegalStateException("O nó " + pai.getValor() + " já tem um filho à " + lado.rotulo() + ".");
        }
    }
}
