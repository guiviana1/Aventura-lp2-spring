package lp2.aventura.spring.exception;

// Base de todas as exceções do jogo
public abstract class JogoException extends RuntimeException {
    protected JogoException(String mensagem) {
        super(mensagem);
    }
}
