package lp2.aventura.spring.service;

import java.util.List;
import java.util.Random;
import lp2.aventura.spring.arvore.ArvoreBinaria;
import lp2.aventura.spring.arvore.NoArvore;
import lp2.aventura.spring.model.cenario.Cenario;
import lp2.aventura.spring.model.inimigo.Dragao;
import lp2.aventura.spring.model.inimigo.Esqueleto;
import lp2.aventura.spring.model.inimigo.Goblin;
import lp2.aventura.spring.model.inimigo.Lobo;
import lp2.aventura.spring.model.inimigo.Troll;
import org.springframework.stereotype.Service;

// Monta o mapa da aventura como uma árvore binária de decisão
@Service
public class MapaService {
    public static final String FLORESTA = "Floresta Sombria";
    public static final String PANTANO = "Pântano Nebuloso";
    public static final String CAVERNA = "Caverna de Cristal";
    public static final String CRIPTA = "Cripta Esquecida";
    public static final String TORRE = "Torre do Feiticeiro";
    public static final String COVIL = "Covil do Dragão";
    public static final String MINA = "Mina Abandonada";

    private final Random random;

    public MapaService(Random random) {
        this.random = random;
    }

    // Cada partida recebe um mapa novo, com inimigos novos
    public ArvoreBinaria<Cenario> criarMapa() {
        ArvoreBinaria<Cenario> mapa = new ArvoreBinaria<>();

        NoArvore<Cenario> floresta = mapa.definirRaiz(new Cenario(FLORESTA,
            "Você deixa a vila de Pedravale ao amanhecer. A maldição que seca as plantações nasceu além desta "
                + "floresta, onde as árvores sussurram e goblins armam emboscadas entre as raízes.",
            List.of(new Goblin("Goblin Batedor", 25, 5, random), new Goblin("Goblin da Floresta", 30, 6, random)),
            false));

        NoArvore<Cenario> pantano = mapa.inserirEsquerda(floresta, "Seguir a trilha do rio", new Cenario(PANTANO,
            "A trilha do rio termina num pântano coberto por uma névoa fria. Luzes pálidas dançam sobre a água "
                + "parada, e algo faminto respira entre os juncos.",
            List.of(new Lobo("Lobo do Pântano", 40, 7)),
            false));

        NoArvore<Cenario> caverna = mapa.inserirDireita(floresta, "Subir a encosta rochosa", new Cenario(CAVERNA,
            "Uma fenda na encosta leva a uma caverna onde cristais pulsam com a luz roxa da maldição. "
                + "O chão treme a cada passo de algo enorme.",
            List.of(new Troll("Troll da Caverna", 55, 9)),
            false));

        // Os quatro finais da aventura (folhas da árvore)
        mapa.inserirEsquerda(pantano, "Explorar as ruínas", new Cenario(CRIPTA,
            "Sob ruínas cobertas de musgo, degraus descem até uma cripta selada. Num trono de pedra, um rei morto "
                + "há séculos ergue a cabeça, e a maldição se agita ao redor dele.",
            List.of(new Esqueleto("Esqueleto Guardião", 40, 9), new Esqueleto("Rei Esqueleto", 75, 12)),
            true));

        mapa.inserirDireita(pantano, "Ir até a torre", new Cenario(TORRE,
            "Uma torre negra rasga a névoa. No topo, o feiticeiro que lançou a maldição tornou-se um Lich, "
                + "e uma fera espectral guarda a escada em espiral.",
            List.of(new Lobo("Lobo Espectral", 45, 8), new Esqueleto("Lich da Torre", 70, 13)),
            true));

        mapa.inserirEsquerda(caverna, "Seguir o calor", new Cenario(COVIL,
            "O ar fica quente demais para respirar. Sobre montanhas de ouro enegrecido repousa o Dragão Ancião, "
                + "e cada sopro dele espalha a maldição pelo vale.",
            List.of(new Dragao("Dragão Ancião", 110, 14)),
            true));

        mapa.inserirDireita(caverna, "Descer aos túneis", new Cenario(MINA,
            "Os túneis levam a uma mina esquecida, onde goblins escavam uma pedra negra que pulsa como um coração. "
                + "Diante dela, o Troll Rei monta guarda.",
            List.of(new Goblin("Goblin Minerador", 30, 6, random), new Troll("Troll Rei", 85, 11)),
            true));

        return mapa;
    }

    // Texto do final, de acordo com o cenário onde a aventura terminou
    public List<String> desfecho(Cenario cenario) {
        return switch (cenario.getNome()) {
            case CRIPTA -> List.of(
                "Final: O Descanso dos Reis",
                "O Rei Esqueleto vira pó e sua coroa amaldiçoada se parte. Os mortos voltam a dormir e, em "
                    + "Pedravale, a primeira chuva em meses cai sobre os campos.");
            case TORRE -> List.of(
                "Final: As Estrelas Voltam",
                "O Lich se desfaz em cinzas e o grimório que alimentava a maldição se fecha para sempre. A névoa "
                    + "abandona o pântano e as estrelas voltam a brilhar sobre Pedravale.");
            case COVIL -> List.of(
                "Final: O Matador de Dragões",
                "O Dragão Ancião tomba e o fogo em seu peito se apaga. Sem o seu sopro, as cinzas do vale viram "
                    + "terra fértil, e os bardos de Pedravale cantarão o seu nome por gerações.");
            case MINA -> List.of(
                "Final: O Coração da Montanha",
                "Com o Troll Rei derrotado, você estilhaça a pedra negra no fundo da mina. Um clarão percorre os "
                    + "túneis, a maldição se desfaz como poeira e Pedravale reabre a mina, agora livre.");
            default -> List.of("A maldição foi quebrada e Pedravale está a salvo.");
        };
    }
}
