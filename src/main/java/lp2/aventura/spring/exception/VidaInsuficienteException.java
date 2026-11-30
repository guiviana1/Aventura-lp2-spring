package lp2.aventura.spring.exception;

// Herói sem vida suficiente para a ação
public class VidaInsuficienteException extends JogoException {
    public VidaInsuficienteException(String mensagem) {
        super(mensagem);
    }
}
