package lp2.aventura.spring.service;

import java.util.List;
import lp2.aventura.spring.arvore.ArvoreBinaria;
import lp2.aventura.spring.model.cenario.Cenario;
import lp2.aventura.spring.model.inimigo.Inimigo;
import lp2.aventura.spring.model.item.Arma;
import lp2.aventura.spring.model.item.Item;
import lp2.aventura.spring.model.item.Pocao;
import lp2.aventura.spring.model.item.Reliquia;
import lp2.aventura.spring.model.missao.Missao;
import lp2.aventura.spring.model.personagem.Personagem;
import org.springframework.stereotype.Service;

@Service
public class MissaoService {

    // Uma missão por cenário: derrotar o chefe do lugar
    public List<Missao> criarMissoes(ArvoreBinaria<Cenario> mapa) {
        return mapa.preOrdem().stream()
            .filter(cenario -> cenario.getChefe() != null)
            .map(this::missaoDoCenario)
            .toList();
    }

    public List<String> concluir(Missao missao, Personagem heroi) {
        if (missao == null) {
            return List.of();
        }
        return missao.concluir(heroi);
    }

    private Missao missaoDoCenario(Cenario cenario) {
        Inimigo chefe = cenario.getChefe();
        String objetivo = "Derrote o " + chefe.getNome();
        return switch (cenario.getNome()) {
            case MapaService.FLORESTA -> new Missao("Problemas na Floresta", objetivo, chefe,
                pocaoDeCura(), 20);
            case MapaService.PANTANO -> new Missao("Uivos na Névoa", objetivo, chefe,
                List.of(new Arma("Espada de Ferro", 35, 6), pocaoDeCura()), 30);
            case MapaService.CAVERNA -> new Missao("O Gigante de Cristal", objetivo, chefe,
                List.of(new Arma("Machado de Guerra", 45, 8), pocaoDeCura()), 30);
            case MapaService.CRIPTA -> new Missao("Ossos Inquietos", objetivo, chefe,
                new Reliquia("Coroa do Rei Esqueleto", 150, "Coroa rachada que prendia os mortos ao mundo."), 150);
            case MapaService.TORRE -> new Missao("A Queda do Lich", objetivo, chefe,
                new Reliquia("Grimório Proibido", 160, "O livro de onde a maldição foi lida pela primeira vez."), 160);
            case MapaService.COVIL -> new Missao("Matador de Dragões", objetivo, chefe,
                new Reliquia("Escama do Dragão Ancião", 200, "Ainda morna, brilha como brasa ao toque."), 200);
            case MapaService.MINA -> new Missao("O Coração da Montanha", objetivo, chefe,
                new Reliquia("Fragmento da Pedra Negra", 170, "Um caco inerte do coração da maldição."), 170);
            default -> new Missao("Limpar " + cenario.getNome(), objetivo, chefe, pocaoDeCura(), 10);
        };
    }

    private Item pocaoDeCura() {
        return new Pocao("Poção de Cura", 20, 30);
    }
}
