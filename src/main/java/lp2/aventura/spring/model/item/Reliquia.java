package lp2.aventura.spring.model.item;

// Tesouro de fim de jornada: vale ouro, mas não pode ser usado
public class Reliquia extends Item {
    private final String historia;

    public Reliquia(String nome, int valor, String historia) {
        super(nome, valor);
        this.historia = historia;
    }

    public String getHistoria() {
        return historia;
    }

    @Override
    public String getDescricao() {
        return getNome() + " (relíquia, vale " + getValor() + ") — " + historia;
    }
}
