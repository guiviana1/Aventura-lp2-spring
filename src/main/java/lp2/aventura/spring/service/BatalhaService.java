package lp2.aventura.spring.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lp2.aventura.spring.exception.AcaoInvalidaException;
import lp2.aventura.spring.exception.PartidaEncerradaException;
import lp2.aventura.spring.model.Partida;
import lp2.aventura.spring.model.cenario.Cenario;
import lp2.aventura.spring.model.inimigo.Inimigo;
import lp2.aventura.spring.model.personagem.Personagem;
import org.springframework.stereotype.Service;

// Regras de combate por turno
@Service
public class BatalhaService {
    private final MissaoService missaoService;
    private final MapaService mapaService;

    public BatalhaService(MissaoService missaoService, MapaService mapaService) {
        this.missaoService = missaoService;
        this.mapaService = mapaService;
    }

    public void garantirEmAndamento(Partida partida) {
        if (partida.isEncerrada()) {
            throw new PartidaEncerradaException("A partida " + partida.getId() + " já foi encerrada ("
                + partida.getSituacao() + ").");
        }
    }

    public List<String> turnoDeAtaque(Partida partida) {
        garantirEmAndamento(partida);
        Inimigo inimigo = inimigoPresente(partida);
        List<String> eventos = new ArrayList<>(partida.getHeroi().atacar(inimigo));
        eventos.addAll(resolverGolpe(partida, inimigo));
        return eventos;
    }

    // Mesma lógica do ataque, mas com a habilidade especial da classe
    public List<String> turnoDeHabilidade(Partida partida) {
        garantirEmAndamento(partida);
        Inimigo inimigo = inimigoPresente(partida);
        List<String> eventos = new ArrayList<>(partida.getHeroi().usarHabilidade(inimigo));
        eventos.addAll(resolverGolpe(partida, inimigo));
        return eventos;
    }

    public List<String> revideDoInimigo(Partida partida) {
        Personagem heroi = partida.getHeroi();
        Inimigo inimigo = partida.getInimigoAtual();
        if (inimigo == null) {
            return List.of();
        }
        List<String> eventos = new ArrayList<>(inimigo.atacar(heroi));
        eventos.add("Vida de " + heroi.getNome() + ": " + heroi.getVida() + "/" + heroi.getVidaMaxima());
        eventos.add("Vida de " + inimigo.getNome() + ": " + inimigo.getVida() + "/" + inimigo.getVidaMaxima());
        if (!heroi.isVivo()) {
            partida.perder();
            eventos.add(heroi.getNome() + " foi derrotado. Fim da aventura.");
            eventos.add("=== FIM DE JOGO ===");
        }
        return eventos;
    }

    // Opções de caminho já formatadas, ex.: "esquerda: Seguir a trilha do rio → Pântano Nebuloso"
    public List<String> descreverOpcoes(Partida partida) {
        List<String> linhas = new ArrayList<>();
        for (Map.Entry<String, String> opcao : partida.getOpcoesDeCaminho().entrySet()) {
            linhas.add(opcao.getKey() + ": " + opcao.getValue());
        }
        return linhas;
    }

    private Inimigo inimigoPresente(Partida partida) {
        Inimigo inimigo = partida.getInimigoAtual();
        if (inimigo == null) {
            throw new AcaoInvalidaException("Não há inimigos aqui. Avance pelo caminho.");
        }
        return inimigo;
    }

    // Depois do golpe do herói: o inimigo morreu ou revida
    private List<String> resolverGolpe(Partida partida, Inimigo inimigo) {
        if (inimigo.isVivo()) {
            return revideDoInimigo(partida);
        }
        List<String> eventos = new ArrayList<>();
        eventos.add(inimigo.getNome() + " foi derrotado.");
        eventos.addAll(missaoService.concluir(partida.missaoDe(inimigo), partida.getHeroi()));

        Cenario cenario = partida.getCenarioAtual();
        if (!cenario.isLimpo()) {
            eventos.add("Surge: " + cenario.getInimigoAtual().getNome());
        } else if (cenario.isFinalDaAventura()) {
            partida.vencer();
            eventos.add("=== VITÓRIA ===");
            eventos.addAll(mapaService.desfecho(cenario));
            eventos.add("AVENTURA CONCLUÍDA! Parabéns, aventureiro!");
        } else {
            eventos.add(cenario.getNome() + " está livre! Escolha seu caminho:");
            eventos.addAll(descreverOpcoes(partida));
        }
        return eventos;
    }
}
