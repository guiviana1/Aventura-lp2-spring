package lp2.aventura.spring.controller.dto;

import java.util.List;
import java.util.stream.IntStream;
import lp2.aventura.spring.model.item.Item;
import lp2.aventura.spring.model.personagem.Personagem;

// "posicao" é a mesma usada em /usar-item/{posicao} e /equipar/{posicao} (começa em 1)
public record ItemResponse(int posicao, String nome, String tipo, int valor, String descricao) {

    public static ItemResponse de(Item item, List<Item> inventario) {
        if (item == null) {
            return null;
        }
        return new ItemResponse(posicaoDe(item, inventario), item.getNome(), item.getTipo(), item.getValor(),
            item.getDescricao());
    }

    // Converte uma seleção de itens mantendo a posição de cada um no inventário completo
    public static List<ItemResponse> listar(Personagem heroi, List<Item> itens) {
        List<Item> inventario = heroi.getItens();
        return itens.stream()
            .map(item -> de(item, inventario))
            .toList();
    }

    // Compara por identidade: duas poções iguais continuam com posições diferentes
    private static int posicaoDe(Item item, List<Item> inventario) {
        return IntStream.range(0, inventario.size())
            .filter(i -> inventario.get(i) == item)
            .findFirst()
            .orElse(-1) + 1;
    }
}
