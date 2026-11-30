package lp2.aventura.spring.exception;

public class PartidaNaoEncontradaException extends JogoException {
    public PartidaNaoEncontradaException(long id) {
        super("Partida " + id + " não encontrada.");
    }
}
