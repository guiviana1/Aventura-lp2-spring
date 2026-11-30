package lp2.aventura.spring.model.personagem;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import lp2.aventura.spring.exception.ItemIndisponivelException;
import lp2.aventura.spring.exception.ItemNaoUsavelException;
import lp2.aventura.spring.exception.VidaInsuficienteException;
import lp2.aventura.spring.model.Combatente;
import lp2.aventura.spring.model.item.Arma;
import lp2.aventura.spring.model.item.Inventario;
import lp2.aventura.spring.model.item.Item;
import lp2.aventura.spring.model.item.Pocao;
import lp2.aventura.spring.model.item.Usavel;

// Herói controlado pelo jogador; cada classe ataca de um jeito
public abstract class Personagem implements Combatente {
    private final long id;
    private final String nome;
    private final int vidaMaxima;
    private int vida;
    private int ouro;
    private final Inventario<Item> inventario = new Inventario<>();
    private Arma armaEquipada;

    protected Personagem(long id, String nome, int vidaMaxima) {
        this.id = id;
        this.nome = nome;
        this.vidaMaxima = vidaMaxima;
        this.vida = vidaMaxima;
        this.ouro = 0;
    }

    @Override
    public abstract List<String> atacar(Combatente alvo);

    public abstract List<String> usarHabilidade(Combatente alvo);

    public abstract String getNomeHabilidade();

    public abstract ClassePersonagem getClasse();

    // Texto do custo da habilidade, ex.: "custa 15 de vida"
    public abstract String getCustoHabilidade();

    protected int getBonusArma() {
        return armaEquipada == null ? 0 : armaEquipada.getBonusDano();
    }

    // Habilidades que custam vida não podem matar o próprio herói
    protected void sacrificarVida(int custo) {
        if (vida <= custo) {
            throw new VidaInsuficienteException(nome + " precisa de mais de " + custo
                + " de vida para usar " + getNomeHabilidade() + " (vida atual: " + vida + ").");
        }
        vida -= custo;
    }

    @Override
    public void receberDano(int dano) {
        vida = Math.max(0, vida - dano);
    }

    // Devolve quanto de vida foi realmente recuperado
    public int curar(int pontos) {
        int antes = vida;
        vida = Math.min(vidaMaxima, vida + Math.max(0, pontos));
        return vida - antes;
    }

    // Descanso na fogueira; o Mago sobrescreve para recuperar mana também
    public List<String> descansar(int cura) {
        int recuperado = curar(cura);
        String situacao = recuperado > 0 ? "Recuperou " + recuperado + " de vida" : "A vida já estava cheia";
        List<String> eventos = new ArrayList<>();
        eventos.add(nome + " acende uma fogueira e descansa. " + situacao + " (" + vida + "/" + vidaMaxima + ").");
        return eventos;
    }

    public boolean isVidaCheia() {
        return vida >= vidaMaxima;
    }

    public void adicionarOuro(int quantidade) {
        if (quantidade > 0) {
            ouro += quantidade;
        }
    }

    public void adicionarItem(Item item) {
        inventario.adicionar(item);
    }

    public Item itemNaPosicao(int posicao) {
        List<Item> itens = inventario.getItens();
        if (posicao < 1 || posicao > itens.size()) {
            throw new ItemIndisponivelException("Não existe item na posição " + posicao + ".");
        }
        return itens.get(posicao - 1);
    }

    public String usarItem(int posicao) {
        Item item = itemNaPosicao(posicao);
        if (!(item instanceof Usavel usavel)) {
            throw new ItemNaoUsavelException("Não é possível usar " + item.getNome() + " diretamente.");
        }
        String mensagem = usavel.usar(this);
        inventario.remover(item);
        return mensagem;
    }

    // Equipa a arma que está de fato no inventário (não a cópia recebida)
    public String equipar(Arma arma) {
        if (!(inventario.procurar(arma) instanceof Arma armaDoInventario)) {
            throw new ItemIndisponivelException(arma.getNome() + " não está no inventário.");
        }
        if (armaDoInventario == armaEquipada) {
            return nome + " já está usando " + armaDoInventario.getNome() + ".";
        }
        armaEquipada = armaDoInventario;
        return nome + " equipou " + armaDoInventario.getNome() + ".";
    }

    // Bebe a primeira poção do inventário (busca com stream)
    public String beberPocao() {
        Pocao pocao = getPocoes().stream()
            .findFirst()
            .orElseThrow(() -> new ItemIndisponivelException("Nenhuma poção disponível no inventário."));
        String mensagem = pocao.usar(this);
        inventario.remover(pocao);
        return mensagem;
    }

    public List<Pocao> getPocoes() {
        return itensDoTipo(Pocao.class);
    }

    // Filtra os itens com um critério passado como lambda (devolve uma lista nova)
    public List<Item> filtrarItens(Predicate<? super Item> criterio) {
        return inventario.filtrar(criterio);
    }

    // Ex.: itensDoTipo(Arma.class) devolve só as armas, já convertidas
    public <R> List<R> itensDoTipo(Class<R> tipo) {
        return inventario.doTipo(tipo);
    }

    public int getValorInventario() {
        return inventario.getItens().stream()
            .mapToInt(Item::getValor)
            .sum();
    }

    @Override
    public boolean isVivo() {
        return vida > 0;
    }

    public long getId() {
        return id;
    }

    @Override
    public String getNome() {
        return nome;
    }

    @Override
    public int getVida() {
        return vida;
    }

    @Override
    public int getVidaMaxima() {
        return vidaMaxima;
    }

    public int getOuro() {
        return ouro;
    }

    // Só leitura: o inventário muda apenas pelos métodos do próprio herói
    public List<Item> getItens() {
        return inventario.getItens();
    }

    public boolean isInventarioVazio() {
        return inventario.isVazio();
    }

    public Arma getArmaEquipada() {
        return armaEquipada;
    }
}
