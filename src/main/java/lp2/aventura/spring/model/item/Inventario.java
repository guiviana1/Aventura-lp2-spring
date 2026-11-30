package lp2.aventura.spring.model.item;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

public class Inventario<T> {
    private final List<T> itens = new ArrayList<>();

    public void adicionar(T elemento) {
        itens.add(elemento);
    }

    public boolean remover(T elemento) {
        return itens.remove(elemento);
    }

    public T procurar(T elemento) {
        int posicao = itens.indexOf(elemento);
        if (posicao == -1) {
            return null;
        }
        return itens.get(posicao);
    }

    // Filtra com qualquer critério passado como lambda
    public List<T> filtrar(Predicate<? super T> criterio) {
        return itens.stream()
            .filter(criterio)
            .toList();
    }

    public Optional<T> buscarPrimeiro(Predicate<? super T> criterio) {
        return itens.stream()
            .filter(criterio)
            .findFirst();
    }

    // Ex.: doTipo(Pocao.class) devolve só as poções, já convertidas
    public <R> List<R> doTipo(Class<R> tipo) {
        return itens.stream()
            .filter(tipo::isInstance)
            .map(tipo::cast)
            .toList();
    }

    public List<T> ordenar(Comparator<? super T> comparador) {
        return itens.stream()
            .sorted(comparador)
            .toList();
    }

    public List<T> getItens() {
        return new ArrayList<>(itens);
    }

    public int getTamanho() {
        return itens.size();
    }

    public boolean isVazio() {
        return itens.isEmpty();
    }
}
