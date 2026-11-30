package lp2.aventura.spring.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import lp2.aventura.spring.arvore.ArvoreBinaria;
import lp2.aventura.spring.arvore.Direcao;
import lp2.aventura.spring.arvore.NoArvore;
import lp2.aventura.spring.exception.AcaoInvalidaException;
import lp2.aventura.spring.exception.CaminhoInvalidoException;
import lp2.aventura.spring.exception.PartidaNaoEncontradaException;
import lp2.aventura.spring.exception.VidaInsuficienteException;
import lp2.aventura.spring.model.Partida;
import lp2.aventura.spring.model.SituacaoPartida;
import lp2.aventura.spring.model.cenario.Cenario;
import lp2.aventura.spring.model.inimigo.Inimigo;
import lp2.aventura.spring.model.missao.Missao;
import lp2.aventura.spring.model.personagem.ClassePersonagem;
import lp2.aventura.spring.model.personagem.Personagem;
import org.springframework.stereotype.Service;

// Cria e controla as partidas (usado pela API REST e pelo terminal)
@Service
public class JogoService {
    public static final String NOME_PADRAO = "Kael";
    public static final int VIDA_MINIMA_PARA_AVANCAR = 20;
    public static final int CURA_DESCANSO = 30;

    private final Map<Long, Partida> partidas = new ConcurrentHashMap<>();
    private final AtomicLong proximoId = new AtomicLong(1);

    private final PersonagemService personagemService;
    private final MissaoService missaoService;
    private final BatalhaService batalhaService;
    private final MapaService mapaService;

    public JogoService(PersonagemService personagemService, MissaoService missaoService,
                       BatalhaService batalhaService, MapaService mapaService) {
        this.personagemService = personagemService;
        this.missaoService = missaoService;
        this.batalhaService = batalhaService;
        this.mapaService = mapaService;
    }

    public Partida criarPartida(String nomeHeroi, ClassePersonagem classe) {
        String nome = (nomeHeroi == null || nomeHeroi.isBlank()) ? NOME_PADRAO : nomeHeroi.trim();
        ClassePersonagem classeEscolhida = classe == null ? ClassePersonagem.GUERREIRO : classe;
        Personagem heroi = personagemService.criarHeroi(nome, classeEscolhida);
        ArvoreBinaria<Cenario> mapa = mapaService.criarMapa();
        List<Missao> missoes = missaoService.criarMissoes(mapa);

        Partida partida = new Partida(proximoId.getAndIncrement(), heroi, mapa, missoes);
        List<String> eventos = new ArrayList<>();
        eventos.add("=== AVENTURA SOLO ===");
        eventos.add("Uma maldição se espalha pelas terras de Pedravale: plantações secam, os mortos não "
            + "descansam e as feras enlouquecem.");
        eventos.add(heroi.getNome() + ", o " + classeEscolhida.getNome()
            + ", parte da vila para encontrar a origem do mal e destruí-la.");
        eventos.addAll(narrarChegada(partida));
        partida.registrarEventos(eventos);
        partidas.put(partida.getId(), partida);
        return partida;
    }

    public List<Partida> listarPartidas() {
        return listarPartidas(null);
    }

    // situacao == null devolve todas
    public List<Partida> listarPartidas(SituacaoPartida situacao) {
        return partidas.values().stream()
            .filter(partida -> situacao == null || partida.getSituacao() == situacao)
            .sorted(Comparator.comparingLong(Partida::getId))
            .toList();
    }

    public Partida buscar(long id) {
        Partida partida = partidas.get(id);
        if (partida == null) {
            throw new PartidaNaoEncontradaException(id);
        }
        return partida;
    }

    public Partida atacar(long id) {
        Partida partida = buscar(id);
        synchronized (partida) {
            partida.registrarEventos(batalhaService.turnoDeAtaque(partida));
        }
        return partida;
    }

    public Partida usarHabilidade(long id) {
        Partida partida = buscar(id);
        synchronized (partida) {
            partida.registrarEventos(batalhaService.turnoDeHabilidade(partida));
        }
        return partida;
    }

    // Bebe a primeira poção; se houver inimigo, ele aproveita para revidar
    public Partida curar(long id) {
        Partida partida = buscar(id);
        synchronized (partida) {
            batalhaService.garantirEmAndamento(partida);
            List<String> eventos = new ArrayList<>();
            eventos.add(partida.getHeroi().beberPocao());
            eventos.addAll(batalhaService.revideDoInimigo(partida));
            partida.registrarEventos(eventos);
        }
        return partida;
    }

    // Só com o cenário limpo e uma vez por cenário
    public Partida descansar(long id) {
        Partida partida = buscar(id);
        synchronized (partida) {
            batalhaService.garantirEmAndamento(partida);
            if (partida.getInimigoAtual() != null) {
                throw new AcaoInvalidaException("Não é possível descansar com inimigos por perto.");
            }
            if (partida.isDescansouNoCenario()) {
                throw new AcaoInvalidaException("Você já descansou neste cenário. Avance para descansar de novo.");
            }
            // Polimorfismo: o Mago também recupera mana
            List<String> eventos = partida.getHeroi().descansar(CURA_DESCANSO);
            partida.marcarDescanso();
            partida.registrarEventos(eventos);
        }
        return partida;
    }

    public Partida usarItem(long id, int posicao) {
        Partida partida = buscar(id);
        synchronized (partida) {
            batalhaService.garantirEmAndamento(partida);
            List<String> eventos = new ArrayList<>();
            eventos.add(personagemService.usarItem(partida.getHeroi(), posicao));
            eventos.addAll(batalhaService.revideDoInimigo(partida));
            partida.registrarEventos(eventos);
        }
        return partida;
    }

    public Partida equipar(long id, int posicao) {
        Partida partida = buscar(id);
        synchronized (partida) {
            batalhaService.garantirEmAndamento(partida);
            partida.registrarEventos(List.of(personagemService.equipar(partida.getHeroi(), posicao)));
        }
        return partida;
    }

    // Desce um nível na árvore de decisão
    public Partida avancar(long id, Direcao direcao) {
        Partida partida = buscar(id);
        synchronized (partida) {
            batalhaService.garantirEmAndamento(partida);
            Cenario atual = partida.getCenarioAtual();
            if (atual.isFinalDaAventura()) {
                throw new CaminhoInvalidoException(atual.getNome() + " é o fim da jornada: não há para onde avançar.");
            }
            if (!atual.isLimpo()) {
                throw new AcaoInvalidaException("Derrote " + partida.getInimigoAtual().getNome() + " antes de avançar.");
            }
            Personagem heroi = partida.getHeroi();
            if (heroi.getVida() < VIDA_MINIMA_PARA_AVANCAR) {
                throw new VidaInsuficienteException("Vida insuficiente para seguir viagem (" + heroi.getVida()
                    + "). Recupere ao menos " + VIDA_MINIMA_PARA_AVANCAR + " de vida antes de avançar.");
            }
            partida.avancar(direcao);
            List<String> eventos = new ArrayList<>();
            NoArvore<Cenario> no = partida.noAtual();
            eventos.add(heroi.getNome() + " decide: " + no.getEscolha() + ".");
            eventos.addAll(narrarChegada(partida));
            partida.registrarEventos(eventos);
        }
        return partida;
    }

    // Narra o cenário em que o herói acabou de chegar
    private List<String> narrarChegada(Partida partida) {
        Cenario cenario = partida.getCenarioAtual();
        List<String> eventos = new ArrayList<>();
        eventos.add("--- " + cenario.getNome() + " ---");
        eventos.add(cenario.getDescricao());
        if (cenario.isFinalDaAventura()) {
            eventos.add("Este é o fim da jornada: derrote " + cenario.getChefe().getNome()
                + " para quebrar a maldição.");
        }
        Inimigo inimigo = cenario.getInimigoAtual();
        if (inimigo != null) {
            eventos.add("Você encontrou: " + inimigo.getNome());
        }
        return eventos;
    }
}
