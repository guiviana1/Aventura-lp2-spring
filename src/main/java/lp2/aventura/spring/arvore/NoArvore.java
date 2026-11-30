package lp2.aventura.spring.arvore;

// Nó da árvore binária: guarda um valor e o texto da escolha que leva até ele
public class NoArvore<T> {
    private final T valor;
    private final String escolha;
    private NoArvore<T> esquerda;
    private NoArvore<T> direita;

    public NoArvore(T valor, String escolha) {
        this.valor = valor;
        this.escolha = escolha;
    }

    public T getValor() {
        return valor;
    }

    public String getEscolha() {
        return escolha;
    }

    public NoArvore<T> getEsquerda() {
        return esquerda;
    }

    public NoArvore<T> getDireita() {
        return direita;
    }

    public boolean isFolha() {
        return esquerda == null && direita == null;
    }

    public NoArvore<T> filho(Direcao direcao) {
        return direcao == Direcao.ESQUERDA ? esquerda : direita;
    }

    // Só a própria árvore pendura filhos (encapsulamento)
    void definirEsquerda(NoArvore<T> no) {
        this.esquerda = no;
    }

    void definirDireita(NoArvore<T> no) {
        this.direita = no;
    }
}
