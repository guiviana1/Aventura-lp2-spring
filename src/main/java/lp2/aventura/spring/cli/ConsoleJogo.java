package lp2.aventura.spring.cli;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lp2.aventura.spring.arvore.Direcao;
import lp2.aventura.spring.exception.JogoException;
import lp2.aventura.spring.model.Partida;
import lp2.aventura.spring.model.SituacaoPartida;
import lp2.aventura.spring.model.inimigo.Inimigo;
import lp2.aventura.spring.model.personagem.ClassePersonagem;
import lp2.aventura.spring.model.personagem.Guerreiro;
import lp2.aventura.spring.model.personagem.Mago;
import lp2.aventura.spring.model.personagem.Personagem;
import lp2.aventura.spring.service.JogoService;
import lp2.aventura.spring.service.MapaService;
import lp2.aventura.spring.service.PersonagemService;

// Jogo completo pelo terminal: menus e laço da partida; usa os mesmos serviços da API REST
public class ConsoleJogo {
    public static final String URL_PADRAO = "http://localhost:8080";

    // Números fixos do menu da partida: a mesma tecla faz sempre a mesma coisa
    static final int ATACAR = 1;
    static final int HABILIDADE = 2;
    static final int BEBER_POCAO = 3;
    static final int USAR_ITEM = 4;
    static final int EQUIPAR = 5;
    static final int DESCANSAR = 6;
    static final int AVANCAR = 7;
    static final int INVENTARIO = 8;
    static final int MISSOES = 9;
    static final int MAPA = 10;

    private final JogoService jogoService;
    private final PersonagemService personagemService;
    private final MapaService mapaService;
    private final BufferedReader entrada;
    private final PrintStream saida;
    private final TelaJogo tela;
    private final String urlApi;
    private boolean encerradoPeloJogador = false;

    public ConsoleJogo(JogoService jogoService, PersonagemService personagemService, MapaService mapaService,
                       InputStream entrada, PrintStream saida) {
        this(jogoService, personagemService, mapaService, entrada, saida, URL_PADRAO);
    }

    public ConsoleJogo(JogoService jogoService, PersonagemService personagemService, MapaService mapaService,
                       InputStream entrada, PrintStream saida, String urlApi) {
        this(jogoService, personagemService, mapaService, entrada, saida, urlApi, StandardCharsets.UTF_8);
    }

    // charsetEntrada: a codificação do teclado (no Windows o console costuma usar cp850 ou cp1252)
    public ConsoleJogo(JogoService jogoService, PersonagemService personagemService, MapaService mapaService,
                       InputStream entrada, PrintStream saida, String urlApi, Charset charsetEntrada) {
        this.jogoService = jogoService;
        this.personagemService = personagemService;
        this.mapaService = mapaService;
        this.entrada = new BufferedReader(new InputStreamReader(entrada, charsetEntrada));
        this.saida = saida;
        this.tela = new TelaJogo(saida);
        this.urlApi = urlApi;
    }

    // Laço principal; termina com "Sair" ou quando a entrada acaba (EOF)
    public void executar() {
        try {
            menuPrincipal();
        } catch (FimDaEntrada e) {
            saida.println();
            saida.println("Fim da entrada: saindo do modo terminal.");
        }
    }

    // true se o jogador escolheu "Sair" (e não apenas fechou a entrada)
    public boolean isEncerradoPeloJogador() {
        return encerradoPeloJogador;
    }

    // ---------- Menu principal ----------

    private void menuPrincipal() {
        while (true) {
            saida.println();
            saida.println(TelaJogo.DUPLA);
            saida.println("  AVENTURA SOLO — a maldição de Pedravale");
            saida.println(TelaJogo.DUPLA);
            saida.println("  1) Nova aventura");
            saida.println("  2) Continuar aventura");
            saida.println("  3) Consultar personagens");
            saida.println("  4) Ver mapa da aventura");
            saida.println("  5) Sobre / API REST");
            saida.println("  0) Sair");
            String opcao = perguntar("Escolha uma opção: ");
            if (opcao.equals("0")) {
                saida.println("Até a próxima, aventureiro!");
                encerradoPeloJogador = true;
                return;
            }
            executarComSeguranca(() -> {
                switch (opcao) {
                    case "1" -> novaAventura();
                    case "2" -> continuarAventura();
                    case "3" -> consultarPersonagens();
                    case "4" -> verMapaDaAventura();
                    case "5" -> sobre();
                    default -> tela.aviso("Opção inválida: digite um número de 0 a 5.");
                }
            });
        }
    }

    // Erros do jogo viram avisos; o terminal nunca cai
    private void executarComSeguranca(Runnable acao) {
        try {
            acao.run();
        } catch (FimDaEntrada e) {
            throw e;
        } catch (JogoException e) {
            tela.aviso(e.getMessage());
        } catch (RuntimeException e) {
            tela.aviso("Erro inesperado: " + e.getMessage());
        }
    }

    private void novaAventura() {
        saida.println();
        saida.println("--- Nova aventura ---");
        while (true) {
            String nome = perguntar("Nome do herói (Enter = " + JogoService.NOME_PADRAO + "): ");
            // Confere o tamanho antes de perguntar a classe, para não repetir as duas perguntas
            if (nome.length() > PersonagemService.TAMANHO_MAXIMO_NOME) {
                tela.aviso("O nome do herói deve ter no máximo " + PersonagemService.TAMANHO_MAXIMO_NOME + " caracteres.");
                continue;
            }
            ClassePersonagem classe = escolherClasse();
            try {
                Partida partida = jogoService.criarPartida(nome, classe);
                saida.println("Partida #" + partida.getId() + " criada. Boa sorte, "
                    + partida.getHeroi().getNome() + "!");
                jogar(partida.getId());
                return;
            } catch (JogoException e) {
                tela.aviso(e.getMessage());
            }
        }
    }

    private ClassePersonagem escolherClasse() {
        saida.println("Escolha a classe:");
        saida.println("  1) Guerreiro (vida " + Guerreiro.VIDA_MAXIMA + ") — "
            + ClassePersonagem.GUERREIRO.getDescricao());
        saida.println("  2) Mago (vida " + Mago.VIDA_MAXIMA + ", mana " + Mago.MANA_MAXIMA + ") — "
            + ClassePersonagem.MAGO.getDescricao());
        while (true) {
            try {
                return ClassePersonagem.de(perguntar("Classe (1 ou 2, Enter = Guerreiro): "));
            } catch (JogoException e) {
                tela.aviso(e.getMessage());
            }
        }
    }

    // Lista as partidas em andamento, inclusive as criadas pela API REST
    private void continuarAventura() {
        List<Partida> emAndamento = jogoService.listarPartidas(SituacaoPartida.EM_ANDAMENTO);
        saida.println();
        saida.println("--- Aventuras em andamento ---");
        if (emAndamento.isEmpty()) {
            saida.println("Nenhuma aventura em andamento. Comece uma nova no menu (opção 1).");
            return;
        }
        emAndamento.forEach(partida -> saida.println("  #" + partida.getId() + "  " + resumirPartida(partida)));
        String texto = perguntar("Número da partida (Enter = voltar): ");
        if (texto.isEmpty()) {
            return;
        }
        Long id = paraNumero(texto);
        if (id == null) {
            tela.aviso("Digite apenas o número da partida, por exemplo 1.");
            return;
        }
        jogar(jogoService.buscar(id).getId());
    }

    private String resumirPartida(Partida partida) {
        Personagem heroi = partida.getHeroi();
        return heroi.getNome() + " (" + heroi.getClasse().getNome() + ") — " + partida.getCenarioAtual().getNome()
            + " — vida " + heroi.getVida() + "/" + heroi.getVidaMaxima() + " — ouro " + heroi.getOuro();
    }

    // ---------- Consulta de personagens ----------

    private void consultarPersonagens() {
        while (true) {
            saida.println();
            saida.println("--- Personagens ---");
            saida.println("  1) Listar todos");
            saida.println("  2) Filtrar por classe");
            saida.println("  3) Somente vivos");
            saida.println("  4) Ranking (mais ouro primeiro)");
            saida.println("  5) Detalhes por id");
            saida.println("  0) Voltar");
            String opcao = perguntar("Escolha uma opção: ");
            if (opcao.equals("0") || opcao.isEmpty()) {
                return;
            }
            executarComSeguranca(() -> {
                switch (opcao) {
                    case "1" -> listarPersonagens(personagemService.listar());
                    case "2" -> filtrarPorClasse();
                    case "3" -> listarPersonagens(personagemService.filtrar(null, true));
                    case "4" -> mostrarRanking();
                    case "5" -> detalharPersonagem();
                    default -> tela.aviso("Opção inválida: digite um número de 0 a 5.");
                }
            });
        }
    }

    private void filtrarPorClasse() {
        String texto = perguntar("Classe (guerreiro ou mago, Enter = voltar): ");
        if (texto.isEmpty()) {
            return;
        }
        listarPersonagens(personagemService.filtrar(ClassePersonagem.de(texto), null));
    }

    private void listarPersonagens(List<Personagem> personagens) {
        if (personagens.isEmpty()) {
            saida.println("Nenhum personagem encontrado.");
            return;
        }
        personagens.forEach(p -> saida.println("  " + tela.resumirPersonagem(p)));
    }

    private void mostrarRanking() {
        List<Personagem> ranking = personagemService.ranking();
        if (ranking.isEmpty()) {
            saida.println("Nenhum personagem encontrado.");
            return;
        }
        for (int i = 0; i < ranking.size(); i++) {
            saida.println("  " + (i + 1) + "º " + tela.resumirPersonagem(ranking.get(i)));
        }
    }

    private void detalharPersonagem() {
        Long id = paraNumero(perguntar("Id do personagem: "));
        if (id == null) {
            tela.aviso("Digite apenas o número do personagem, por exemplo 1.");
            return;
        }
        tela.detalharPersonagem(personagemService.buscar(id));
    }

    // ---------- Mapa e sobre ----------

    private void verMapaDaAventura() {
        saida.println();
        saida.println("--- Mapa da aventura (árvore de decisão) ---");
        tela.desenharMapa(mapaService.criarMapa(), null);
    }

    private void sobre() {
        saida.println();
        saida.println("--- Sobre ---");
        tela.imprimirTexto("Aventura Solo é um RPG de texto: o herói parte de Pedravale para quebrar uma maldição. "
            + "Cada escolha de caminho desce um nível da árvore binária de decisão, até um dos quatro finais.");
        tela.imprimirTexto("O terminal e a API REST rodam no mesmo processo e compartilham as partidas: o que você faz "
            + "aqui aparece na API, e vice-versa.");
        saida.println();
        saida.println("API REST: " + urlApi);
        saida.println("  POST /jogo                         nova partida {\"nomeHeroi\":\"Kael\",\"classe\":\"MAGO\"}");
        saida.println("  GET  /jogo?situacao=EM_ANDAMENTO   lista as partidas");
        saida.println("  GET  /jogo/{id}                    estado da partida");
        saida.println("  POST /jogo/{id}/atacar             também /habilidade, /curar, /descansar");
        saida.println("  POST /jogo/{id}/avancar/{direcao}  esquerda ou direita");
        saida.println("  POST /jogo/{id}/usar-item/{posicao} e /jogo/{id}/equipar/{posicao}");
        saida.println("  GET  /jogo/{id}/inventario?tipo=pocao, /missoes, /cenario, /mapa");
        saida.println("  GET  /personagens?classe=MAGO&vivos=true, /personagens/ranking, /personagens/{id}");
        saida.println("  GET  /mapa                         estrutura da árvore de decisão");
        saida.println("Partidas na memória: " + jogoService.listarPartidas().size()
            + " (em andamento: " + jogoService.listarPartidas(SituacaoPartida.EM_ANDAMENTO).size() + ")");
    }

    // ---------- Partida ----------

    private void jogar(long id) {
        boolean mostrarEventos = true;
        String avisoPendente = null;
        while (true) {
            Partida partida = jogoService.buscar(id);
            List<Opcao> opcoes = null;
            // A API pode mexer na mesma partida: lê tudo de uma vez, com a mesma trava das ações
            synchronized (partida) {
                if (partida.isEncerrada()) {
                    tela.mostrarFimDeJogo(partida, mostrarEventos);
                } else {
                    tela.mostrarPainel(partida);
                    if (mostrarEventos) {
                        tela.mostrarEventos(partida);
                    }
                    opcoes = montarOpcoes(partida);
                }
            }
            if (opcoes == null) {
                perguntar("Pressione Enter para voltar ao menu.");
                return;
            }
            if (avisoPendente != null) {
                tela.aviso(avisoPendente);
            }
            mostrarOpcoes(opcoes);
            String escolha = perguntar("> ");
            mostrarEventos = false;
            avisoPendente = null;
            if (escolha.equals("0")) {
                saida.println("Partida #" + id + " pausada. Use \"Continuar aventura\" para voltar a ela.");
                return;
            }
            Opcao opcao = procurarOpcao(opcoes, paraNumero(escolha));
            if (opcao == null) {
                avisoPendente = motivoDaOpcaoIndisponivel(partida, paraNumero(escolha));
                continue;
            }
            try {
                mostrarEventos = opcao.acao().executar();
            } catch (FimDaEntrada e) {
                throw e;
            } catch (JogoException e) {
                avisoPendente = e.getMessage();
            }
        }
    }

    private static Opcao procurarOpcao(List<Opcao> opcoes, Long numero) {
        return opcoes.stream()
            .filter(opcao -> numero != null && opcao.numero() == numero)
            .findFirst()
            .orElse(null);
    }

    // Ex.: apertar 1 (Atacar) depois que o último inimigo caiu não escolhe caminho nenhum
    private static String motivoDaOpcaoIndisponivel(Partida partida, Long numero) {
        if (numero == null || numero < 0 || numero > MAPA) {
            return "Opção inválida: digite um dos números mostrados (0 a " + MAPA + ").";
        }
        Inimigo inimigo = partida.getInimigoAtual();
        if (inimigo == null) {
            return "Não há inimigos aqui. Descanse (" + DESCANSAR + ") ou escolha o caminho (" + AVANCAR + ").";
        }
        return "Indisponível em combate: derrote " + inimigo.getNome() + " primeiro.";
    }

    // Jogadas uma por linha; consultas juntas numa linha só
    private void mostrarOpcoes(List<Opcao> opcoes) {
        saida.println();
        StringBuilder consultas = new StringBuilder(" ");
        for (Opcao opcao : opcoes) {
            if (opcao.consulta()) {
                consultas.append(" ").append(opcao.numero()).append(") ").append(opcao.rotulo()).append("  ");
            } else {
                saida.println("  " + opcao.numero() + ") " + opcao.rotulo());
            }
        }
        saida.println(consultas + " 0) Voltar ao menu (a partida fica salva)");
    }

    // Em combate aparecem 1-2 (atacar/habilidade); com o cenário limpo, 6-7 (descansar/avançar)
    private List<Opcao> montarOpcoes(Partida partida) {
        long id = partida.getId();
        Personagem heroi = partida.getHeroi();
        Inimigo inimigo = partida.getInimigoAtual();
        List<Opcao> opcoes = new ArrayList<>();
        if (inimigo != null) {
            opcoes.add(jogada(ATACAR, "Atacar " + inimigo.getNome(), () -> jogoService.atacar(id)));
            opcoes.add(jogada(HABILIDADE, "Habilidade especial: " + heroi.getNomeHabilidade()
                + " (" + heroi.getCustoHabilidade() + ")", () -> jogoService.usarHabilidade(id)));
        }
        opcoes.add(jogada(BEBER_POCAO, "Beber poção de cura (" + heroi.getPocoes().size() + " no inventário)",
            () -> jogoService.curar(id)));
        opcoes.add(new Opcao(USAR_ITEM, "Usar item", false, () -> usarItem(partida)));
        opcoes.add(new Opcao(EQUIPAR, "Equipar arma", false, () -> equiparArma(partida)));
        if (inimigo == null) {
            String descanso = partida.isDescansouNoCenario() ? "já descansou aqui"
                : "recupera " + JogoService.CURA_DESCANSO + " de vida";
            opcoes.add(jogada(DESCANSAR, "Descansar (" + descanso + ")", () -> jogoService.descansar(id)));
            opcoes.add(new Opcao(AVANCAR, "Escolher o caminho e seguir viagem", false, () -> escolherCaminho(partida)));
        }
        opcoes.add(consulta(INVENTARIO, "Inventário", () -> tela.mostrarInventario(heroi)));
        opcoes.add(consulta(MISSOES, "Missões", () -> tela.mostrarMissoes(partida)));
        opcoes.add(consulta(MAPA, "Mapa", () -> {
            saida.println();
            saida.println("--- Mapa ---");
            tela.desenharMapa(partida.mapa(), partida);
        }));
        return opcoes;
    }

    // Jogada: muda o jogo, então os novos eventos são mostrados em seguida
    private static Opcao jogada(int numero, String rotulo, Runnable acao) {
        return new Opcao(numero, rotulo, false, () -> {
            acao.run();
            return true;
        });
    }

    // Consulta: só mostra informações, o jogo não muda
    private static Opcao consulta(int numero, String rotulo, Runnable acao) {
        return new Opcao(numero, rotulo, true, () -> {
            acao.run();
            return false;
        });
    }

    // Submenu da árvore de decisão: a escolha não pode ser desfeita, então dá para cancelar
    private boolean escolherCaminho(Partida partida) {
        Map<String, String> caminhos = partida.getOpcoesDeCaminho();
        saida.println();
        saida.println("Para onde seguir? (a escolha não pode ser desfeita)");
        for (Map.Entry<String, String> caminho : caminhos.entrySet()) {
            int numero = Direcao.de(caminho.getKey()).ordinal() + 1;
            saida.println("  " + numero + ") " + caminho.getKey() + " — " + caminho.getValue());
        }
        String texto = perguntar("Caminho (1 = esquerda, 2 = direita, Enter = cancelar): ");
        if (texto.isEmpty()) {
            return false;
        }
        jogoService.avancar(partida.getId(), Direcao.de(texto));
        return true;
    }

    private boolean usarItem(Partida partida) {
        Personagem heroi = partida.getHeroi();
        if (heroi.isInventarioVazio()) {
            tela.aviso("O inventário está vazio.");
            return false;
        }
        tela.mostrarInventario(heroi);
        Integer posicao = pedirPosicao("Posição do item a usar (Enter = cancelar): ");
        if (posicao == null) {
            return false;
        }
        jogoService.usarItem(partida.getId(), posicao);
        return true;
    }

    private boolean equiparArma(Partida partida) {
        tela.mostrarArmas(partida.getHeroi());
        Integer posicao = pedirPosicao("Posição da arma a equipar (Enter = cancelar): ");
        if (posicao == null) {
            return false;
        }
        jogoService.equipar(partida.getId(), posicao);
        return true;
    }

    private Integer pedirPosicao(String pergunta) {
        String texto = perguntar(pergunta);
        if (texto.isEmpty()) {
            return null;
        }
        Long numero = paraNumero(texto);
        if (numero == null) {
            tela.aviso("Digite apenas o número da posição.");
            return null;
        }
        // Números enormes não podem "dar a volta" e cair numa posição válida
        if (numero < 1 || numero > Integer.MAX_VALUE) {
            tela.aviso("Não existe item na posição " + numero + ".");
            return null;
        }
        return numero.intValue();
    }

    // ---------- Entrada ----------

    private String perguntar(String pergunta) {
        saida.print(pergunta);
        saida.flush();
        try {
            String linha = entrada.readLine();
            if (linha == null) {
                throw new FimDaEntrada();
            }
            return linha.trim();
        } catch (IOException e) {
            throw new FimDaEntrada();
        }
    }

    private static Long paraNumero(String texto) {
        try {
            return Long.parseLong(texto.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // Uma opção do menu da partida; a ação devolve true se o jogo mudou
    private record Opcao(int numero, String rotulo, boolean consulta, Acao acao) {
    }

    @FunctionalInterface
    private interface Acao {
        boolean executar();
    }

    // Sinaliza que a entrada acabou (Ctrl+D ou fim do arquivo/pipe)
    private static class FimDaEntrada extends RuntimeException {
        FimDaEntrada() {
            super("Fim da entrada");
        }
    }
}
