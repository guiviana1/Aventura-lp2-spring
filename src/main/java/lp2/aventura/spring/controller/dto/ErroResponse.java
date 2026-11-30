package lp2.aventura.spring.controller.dto;

// Corpo das respostas de erro, ex.: {"erro": "Partida 9 não encontrada.", "tipo": "PartidaNaoEncontradaException"}
public record ErroResponse(String erro, String tipo) {

    public static ErroResponse de(Exception e, String mensagem) {
        return new ErroResponse(mensagem, e.getClass().getSimpleName());
    }
}
