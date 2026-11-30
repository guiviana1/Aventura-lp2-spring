package lp2.aventura.spring.exception;

// Item inexistente na posição, sem poções ou fora do inventário
public class ItemIndisponivelException extends JogoException {
    public ItemIndisponivelException(String mensagem) {
        super(mensagem);
    }
}
