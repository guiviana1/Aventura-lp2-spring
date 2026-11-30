package lp2.aventura.spring.exception;

// Direção inválida ou caminho inexistente na árvore
public class CaminhoInvalidoException extends JogoException {
    public CaminhoInvalidoException(String mensagem) {
        super(mensagem);
    }
}
