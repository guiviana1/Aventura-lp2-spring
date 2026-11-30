package lp2.aventura.spring.exception;

// Ação em uma partida que já terminou
public class PartidaEncerradaException extends JogoException {
    public PartidaEncerradaException(String mensagem) {
        super(mensagem);
    }
}
