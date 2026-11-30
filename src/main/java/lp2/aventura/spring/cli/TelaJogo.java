package lp2.aventura.spring.cli;

import java.io.PrintStream;
import java.util.List;
import java.util.stream.Collectors;
import lp2.aventura.spring.arvore.ArvoreBinaria;
import lp2.aventura.spring.arvore.Direcao;
import lp2.aventura.spring.arvore.NoArvore;
import lp2.aventura.spring.model.Partida;
import lp2.aventura.spring.model.SituacaoPartida;
import lp2.aventura.spring.model.cenario.Cenario;
import lp2.aventura.spring.model.inimigo.Inimigo;
import lp2.aventura.spring.model.item.Arma;
import lp2.aventura.spring.model.item.Item;
import lp2.aventura.spring.model.item.Usavel;
import lp2.aventura.spring.model.missao.Missao;
import lp2.aventura.spring.model.personagem.Mago;
import lp2.aventura.spring.model.personagem.Personagem;

// Só desenha no terminal (painel, mapa, inventário, missões); quem decide o fluxo é o ConsoleJogo
public class TelaJogo {
    static final String DUPLA = "=".repeat(64);
    static final String SIMPLES = "-".repeat(64);
    private static final int LARGURA_TEXTO = 76;
    private static final int TAMANHO_BARRA = 20;

    private final PrintStream saida;

    public TelaJogo(PrintStream saida) {
        this.saida = saida;
    }

    public void aviso(String mensagem) {
        saida.println("⚠ " + mensagem);
    }

    // Quebra textos longos (descrições dos cenários) em linhas mais curtas
    public void imprimirTexto(String texto) {
        StringBuilder linha = new StringBuilder();
        for (String palavra : texto.split(" ")) {
            if (linha.length() > 0 && linha.length() + 1 + palavra.length() > LARGURA_TEXTO) {
                saida.println("  " + linha);
                linha.setLength(0);
            }
            if (linha.length() > 0) {
                linha.append(' ');
            }
            linha.append(palavra);
        }
        saida.println("  " + linha);
    }

    // Barra de texto, ex.: [##########----------] 60/120
    static String barra(int atual, int maximo) {
        int cheios = maximo <= 0 ? 0 : (int) Math.ceil((double) Math.max(0, atual) * TAMANHO_BARRA / maximo);
        cheios = Math.min(TAMANHO_BARRA, cheios);
        return "[" + "#".repeat(cheios) + "-".repeat(TAMANHO_BARRA - cheios) + "] " + atual + "/" + maximo;
    }

    // ---------- Mapa (árvore binária de decisão) ----------

    // Desenha a árvore; se houver partida, marca o caminho feito e a posição atual
    public void desenharMapa(ArvoreBinaria<Cenario> mapa, Partida partida) {
        NoArvore<Cenario> raiz = mapa.getRaiz();
        saida.println("  " + descreverNo(raiz, partida));
        desenharFilhos(raiz, "  ", partida);
        String finais = mapa.folhas().stream()
            .map(Cenario::getNome)
            .collect(Collectors.joining(", "));
        saida.println("  Altura: " + mapa.altura() + " | Cenários: " + mapa.tamanho() + " | Finais: " + finais);
        if (partida != null) {
            saida.println("  Caminho percorrido: " + String.join(" → ", partida.getCaminhoPercorrido()));
        }
    }

    private void desenharFilhos(NoArvore<Cenario> no, String prefixo, Partida partida) {
        if (no.getEsquerda() != null) {
            desenharRamo(no.getEsquerda(), Direcao.ESQUERDA, prefixo, no.getDireita() == null, partida);
        }
        if (no.getDireita() != null) {
            desenharRamo(no.getDireita(), Direcao.DIREITA, prefixo, true, partida);
        }
    }

    // Recursivo: desenha o ramo e depois os filhos dele com o recuo aumentado
    private void desenharRamo(NoArvore<Cenario> no, Direcao direcao, String prefixo, boolean ultimo, Partida partida) {
        String ramo = ultimo ? "└── " : "├── ";
        saida.println(prefixo + ramo + direcao.rotulo() + ": \"" + no.getEscolha() + "\" → " + descreverNo(no, partida));
        desenharFilhos(no, prefixo + (ultimo ? "    " : "│   "), partida);
    }

    private String descreverNo(NoArvore<Cenario> no, Partida partida) {
        Cenario cenario = no.getValor();
        StringBuilder texto = new StringBuilder(cenario.getNome());
        if (cenario.isFinalDaAventura()) {
            texto.append(" (FINAL)");
        }
        if (partida == null) {
            String inimigos = cenario.getInimigos().stream()
                .map(Inimigo::getNome)
                .collect(Collectors.joining(", "));
            texto.append(" [").append(inimigos).append("]");
        } else if (no == partida.noAtual()) {
            texto.append("  <== você está aqui");
        } else if (partida.getCaminhoPercorrido().contains(cenario.getNome())) {
            texto.append("  (visitado)");
        }
        return texto.toString();
    }

    // ---------- Partida ----------

    public void mostrarPainel(Partida partida) {
        Personagem heroi = partida.getHeroi();
        Cenario cenario = partida.getCenarioAtual();
        saida.println();
        saida.println(DUPLA);
        saida.println("  Partida #" + partida.getId() + " | " + cenario.getNome()
            + (cenario.isFinalDaAventura() ? " (final)" : ""));
        saida.println("  " + heroi.getNome() + ", o " + heroi.getClasse().getNome());
        saida.println("    Vida " + barra(heroi.getVida(), heroi.getVidaMaxima()));
        if (heroi instanceof Mago mago) {
            saida.println("    Mana " + barra(mago.getMana(), mago.getManaMaxima()));
        }
        saida.println("    Arma: " + descreverArma(heroi) + " | Ouro: " + heroi.getOuro()
            + " | Poções: " + heroi.getPocoes().size());
        Inimigo inimigo = partida.getInimigoAtual();
        if (inimigo == null) {
            saida.println("  Nenhum inimigo à vista.");
        } else {
            int restantes = cenario.getInimigosVivos().size() - 1;
            saida.println("  Inimigo: " + inimigo.getNome() + " (dano " + inimigo.getDano() + ")"
                + (restantes > 0 ? " — e mais " + restantes + " depois dele" : ""));
            saida.println("    Vida " + barra(inimigo.getVida(), inimigo.getVidaMaxima()));
        }
        saida.println(DUPLA);
    }

    public void mostrarEventos(Partida partida) {
        partida.getUltimosEventos().forEach(this::imprimirTexto);
    }

    public void mostrarFimDeJogo(Partida partida, boolean mostrarEventos) {
        Personagem heroi = partida.getHeroi();
        saida.println();
        if (mostrarEventos) {
            mostrarEventos(partida);
            saida.println();
        }
        saida.println(DUPLA);
        saida.println(partida.getSituacao() == SituacaoPartida.VITORIA
            ? "  VITÓRIA! A maldição de Pedravale foi quebrada."
            : "  DERROTA. A maldição continua a se espalhar...");
        saida.println(DUPLA);
        saida.println("  Herói: " + heroi.getNome() + ", o " + heroi.getClasse().getNome()
            + " — vida " + heroi.getVida() + "/" + heroi.getVidaMaxima());
        saida.println("  Caminho percorrido: " + String.join(" → ", partida.getCaminhoPercorrido()));
        saida.println("  Ouro: " + heroi.getOuro() + " | Inimigos derrotados: " + partida.getInimigosDerrotados()
            + " | Valor do inventário: " + heroi.getValorInventario());
        // Só contam as missões dos cenários visitados: as dos outros caminhos nunca estiveram ao alcance
        List<Missao> doCaminho = partida.getMissoesDoCaminho();
        List<Missao> concluidas = doCaminho.stream()
            .filter(Missao::isConcluida)
            .toList();
        saida.println("  Missões concluídas: " + concluidas.size() + "/" + doCaminho.size() + " do caminho percorrido");
        concluidas.forEach(missao -> saida.println("    [x] " + missao.getTitulo()));
        saida.println(SIMPLES);
    }

    // ---------- Inventário, missões e personagens ----------

    public void mostrarInventario(Personagem heroi) {
        List<Item> itens = heroi.getItens();
        saida.println();
        saida.println("Inventário de " + heroi.getNome() + " (" + itens.size() + " itens, valor total "
            + heroi.getValorInventario() + "):");
        if (itens.isEmpty()) {
            saida.println("  (vazio)");
        }
        for (int i = 0; i < itens.size(); i++) {
            saida.println("  " + (i + 1) + ") " + descreverItem(heroi, itens.get(i)));
        }
    }

    // Só as armas, mas com a posição que elas têm no inventário completo
    public void mostrarArmas(Personagem heroi) {
        List<Item> itens = heroi.getItens();
        saida.println();
        saida.println("Armas no inventário:");
        for (int i = 0; i < itens.size(); i++) {
            if (itens.get(i) instanceof Arma) {
                saida.println("  " + (i + 1) + ") " + descreverItem(heroi, itens.get(i)));
            }
        }
    }

    private String descreverItem(Personagem heroi, Item item) {
        String marca = "";
        if (item.equals(heroi.getArmaEquipada())) {
            marca = "  [equipada]";
        } else if (item instanceof Usavel) {
            marca = "  [usável]";
        }
        return item.getDescricao() + marca;
    }

    // [x] concluída, [ ] ainda possível, [-] ficou em outro ramo da árvore
    public void mostrarMissoes(Partida partida) {
        saida.println();
        saida.println("Missões ([x] concluída, [ ] pendente, [-] em outro caminho):");
        for (Missao missao : partida.getMissoes()) {
            Cenario cenario = partida.cenarioDa(missao);
            String local = cenario == null ? "?" : cenario.getNome();
            boolean outroCaminho = partida.isMissaoDeOutroCaminho(missao);
            String marca = missao.isConcluida() ? "[x] " : outroCaminho ? "[-] " : "[ ] ";
            String itens = missao.getRecompensas().stream()
                .map(Item::getNome)
                .collect(Collectors.joining(", "));
            saida.println("  " + marca + missao.getTitulo() + " — " + missao.getDescricao() + " (" + local + ")"
                + (outroCaminho ? " — outro caminho" : ""));
            saida.println("        recompensa: " + missao.getOuroRecompensa() + " moedas + " + itens);
        }
    }

    public String resumirPersonagem(Personagem p) {
        return "#" + p.getId() + " " + p.getNome() + " — " + p.getClasse().getNome() + " — vida " + p.getVida()
            + "/" + p.getVidaMaxima() + " — ouro " + p.getOuro() + (p.isVivo() ? "" : " — derrotado");
    }

    public void detalharPersonagem(Personagem heroi) {
        saida.println();
        saida.println(heroi.getNome() + ", o " + heroi.getClasse().getNome() + " (#" + heroi.getId() + ")"
            + (heroi.isVivo() ? "" : " — derrotado"));
        saida.println("  Vida: " + heroi.getVida() + "/" + heroi.getVidaMaxima());
        if (heroi instanceof Mago mago) {
            saida.println("  Mana: " + mago.getMana() + "/" + mago.getManaMaxima());
        }
        saida.println("  Habilidade: " + heroi.getNomeHabilidade());
        saida.println("  Arma: " + descreverArma(heroi));
        saida.println("  Ouro: " + heroi.getOuro() + " | Valor do inventário: " + heroi.getValorInventario());
        mostrarInventario(heroi);
    }

    private String descreverArma(Personagem heroi) {
        Arma arma = heroi.getArmaEquipada();
        return arma == null ? "nenhuma" : arma.getNome() + " (+" + arma.getBonusDano() + ")";
    }
}
