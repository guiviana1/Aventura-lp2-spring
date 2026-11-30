package lp2.aventura.spring.exception;

// Mago sem mana suficiente para a magia
public class ManaInsuficienteException extends JogoException {
    public ManaInsuficienteException(String mensagem) {
        super(mensagem);
    }
}
