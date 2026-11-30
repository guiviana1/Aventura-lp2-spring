package lp2.aventura.spring.controller.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import lp2.aventura.spring.model.item.Item;
import lp2.aventura.spring.model.personagem.ClassePersonagem;
import lp2.aventura.spring.model.personagem.Mago;
import lp2.aventura.spring.model.personagem.Personagem;

// mana e manaMaxima só aparecem no JSON para o Mago
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PersonagemResponse(long id, String nome, ClassePersonagem classe, int vida, int vidaMaxima,
                                 Integer mana, Integer manaMaxima, int ouro, boolean vivo, String habilidade,
                                 ItemResponse armaEquipada, List<ItemResponse> inventario, int valorInventario) {

    public static PersonagemResponse de(Personagem heroi) {
        Integer mana = null;
        Integer manaMaxima = null;
        if (heroi instanceof Mago mago) {
            mana = mago.getMana();
            manaMaxima = mago.getManaMaxima();
        }
        // Uma única cópia do inventário: lista, arma e valor saem da mesma "foto"
        List<Item> itens = heroi.getItens();
        List<ItemResponse> inventario = itens.stream()
            .map(item -> ItemResponse.de(item, itens))
            .toList();
        ItemResponse arma = ItemResponse.de(heroi.getArmaEquipada(), itens);
        int valorInventario = itens.stream().mapToInt(Item::getValor).sum();
        return new PersonagemResponse(heroi.getId(), heroi.getNome(), heroi.getClasse(), heroi.getVida(),
            heroi.getVidaMaxima(), mana, manaMaxima, heroi.getOuro(), heroi.isVivo(), heroi.getNomeHabilidade(),
            arma, inventario, valorInventario);
    }

    public static List<PersonagemResponse> listar(List<Personagem> herois) {
        return herois.stream()
            .map(PersonagemResponse::de)
            .toList();
    }
}
