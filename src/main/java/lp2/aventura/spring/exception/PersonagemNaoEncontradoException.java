package lp2.aventura.spring.exception;

public class PersonagemNaoEncontradoException extends JogoException {
    public PersonagemNaoEncontradoException(long id) {
        super("Personagem " + id + " não encontrado.");
    }
}
