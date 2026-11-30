package lp2.aventura.spring.exception;

// Ação que não faz sentido no momento
public class AcaoInvalidaException extends JogoException {
    public AcaoInvalidaException(String mensagem) {
        super(mensagem);
    }
}
