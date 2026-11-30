package lp2.aventura.spring.service;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import lp2.aventura.spring.exception.AcaoInvalidaException;
import lp2.aventura.spring.exception.ItemNaoUsavelException;
import lp2.aventura.spring.exception.PersonagemNaoEncontradoException;
import lp2.aventura.spring.model.item.Arma;
import lp2.aventura.spring.model.item.Item;
import lp2.aventura.spring.model.item.Pocao;
import lp2.aventura.spring.model.personagem.ClassePersonagem;
import lp2.aventura.spring.model.personagem.Guerreiro;
import lp2.aventura.spring.model.personagem.Mago;
import lp2.aventura.spring.model.personagem.Personagem;
import org.springframework.stereotype.Service;

// Cria os heróis e guarda todos em memória
@Service
public class PersonagemService {
    public static final int TAMANHO_MAXIMO_NOME = 30;
    public static final List<String> TIPOS_DE_ITEM = List.of("arma", "pocao", "reliquia");

    private final Map<Long, Personagem> personagens = new ConcurrentHashMap<>();
    private final AtomicLong proximoId = new AtomicLong(1);

    public Personagem criarHeroi(String nome, ClassePersonagem classe) {
        if (nome == null || nome.isBlank()) {
            throw new AcaoInvalidaException("O nome do herói não pode ficar em branco.");
        }
        String nomeLimpo = nome.trim();
        if (nomeLimpo.length() > TAMANHO_MAXIMO_NOME) {
            throw new AcaoInvalidaException("O nome do herói deve ter no máximo " + TAMANHO_MAXIMO_NOME + " caracteres.");
        }
        // Quebras de linha e outros caracteres de controle bagunçariam o painel do terminal
        if (nomeLimpo.chars().anyMatch(Character::isISOControl)) {
            throw new AcaoInvalidaException("O nome do herói não pode ter quebras de linha nem caracteres de controle.");
        }
        long id = proximoId.getAndIncrement();
        Personagem heroi;
        Arma armaInicial;
        if (classe == ClassePersonagem.MAGO) {
            heroi = new Mago(id, nomeLimpo);
            armaInicial = new Arma("Cajado de Aprendiz", 10, 2);
        } else {
            heroi = new Guerreiro(id, nomeLimpo);
            armaInicial = new Arma("Espada Curta", 10, 3);
        }
        heroi.adicionarItem(armaInicial);
        heroi.adicionarItem(new Pocao("Poção de Cura", 20, 30));
        heroi.adicionarItem(new Pocao("Poção de Cura", 20, 30));
        heroi.equipar(armaInicial);
        personagens.put(id, heroi);
        return heroi;
    }

    public List<Personagem> listar() {
        return personagens.values().stream()
            .sorted(Comparator.comparingLong(Personagem::getId))
            .toList();
    }

    // Filtros opcionais: null significa "não filtrar"
    public List<Personagem> filtrar(ClassePersonagem classe, Boolean vivos) {
        return listar().stream()
            .filter(p -> classe == null || p.getClasse() == classe)
            .filter(p -> vivos == null || p.isVivo() == vivos)
            .toList();
    }

    // Mais ouro primeiro; empate decidido pela vida
    public List<Personagem> ranking() {
        return listar().stream()
            .sorted(Comparator.comparingInt(Personagem::getOuro).reversed()
                .thenComparing(Comparator.comparingInt(Personagem::getVida).reversed()))
            .toList();
    }

    public Personagem buscar(long id) {
        Personagem personagem = personagens.get(id);
        if (personagem == null) {
            throw new PersonagemNaoEncontradoException(id);
        }
        return personagem;
    }

    // Itens do inventário de um tipo ("arma", "pocao"/"poção", "reliquia"/"relíquia"); vazio devolve tudo
    public List<Item> inventarioPorTipo(Personagem heroi, String tipo) {
        if (tipo == null || tipo.isBlank()) {
            return heroi.getItens();
        }
        String tipoNormalizado = semAcentos(tipo.trim().toLowerCase());
        if (!TIPOS_DE_ITEM.contains(tipoNormalizado)) {
            throw new AcaoInvalidaException("Tipo inválido: " + tipo.trim() + ". Use arma, pocao ou reliquia.");
        }
        return new ArrayList<>(heroi.filtrarItens(item -> item.getTipo().equals(tipoNormalizado)));
    }

    // "poção" -> "pocao": separa os acentos das letras e remove os acentos
    private static String semAcentos(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }

    public String usarItem(Personagem heroi, int posicao) {
        return heroi.usarItem(posicao);
    }

    public String equipar(Personagem heroi, int posicao) {
        Item item = heroi.itemNaPosicao(posicao);
        if (!(item instanceof Arma arma)) {
            throw new ItemNaoUsavelException(item.getNome() + " não é uma arma.");
        }
        return heroi.equipar(arma);
    }
}
