package lp2.aventura.spring.exception;

// Item não pode ser usado ou equipado dessa forma
public class ItemNaoUsavelException extends JogoException {
    public ItemNaoUsavelException(String mensagem) {
        super(mensagem);
    }
}
