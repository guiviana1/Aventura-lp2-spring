package lp2.aventura.spring.controller;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import lp2.aventura.spring.controller.dto.ErroResponse;
import lp2.aventura.spring.exception.JogoException;
import lp2.aventura.spring.exception.PartidaEncerradaException;
import lp2.aventura.spring.exception.PartidaNaoEncontradaException;
import lp2.aventura.spring.exception.PersonagemNaoEncontradoException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

// Converte as exceções (do jogo e do Spring) em respostas HTTP com {"erro": ..., "tipo": ...}
@RestControllerAdvice
public class TratadorDeErros {
    private static final Logger LOG = LoggerFactory.getLogger(TratadorDeErros.class);

    @ExceptionHandler({PartidaNaoEncontradaException.class, PersonagemNaoEncontradoException.class})
    public ResponseEntity<ErroResponse> naoEncontrado(JogoException e) {
        return resposta(HttpStatus.NOT_FOUND, e, e.getMessage());
    }

    @ExceptionHandler(PartidaEncerradaException.class)
    public ResponseEntity<ErroResponse> partidaEncerrada(PartidaEncerradaException e) {
        return resposta(HttpStatus.CONFLICT, e, e.getMessage());
    }

    // Demais regras do jogo: item indisponível, vida/mana insuficiente, caminho ou ação inválida...
    @ExceptionHandler(JogoException.class)
    public ResponseEntity<ErroResponse> regraDoJogo(JogoException e) {
        return resposta(HttpStatus.BAD_REQUEST, e, e.getMessage());
    }

    // JSON malformado no corpo da requisição
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErroResponse> corpoInvalido(HttpMessageNotReadableException e) {
        return resposta(HttpStatus.BAD_REQUEST, e,
            "Corpo da requisição inválido. Exemplo: {\"nomeHeroi\": \"Kael\", \"classe\": \"MAGO\"}.");
    }

    // Ex.: /jogo/abc ou /jogo?situacao=GANHOU
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErroResponse> parametroInvalido(MethodArgumentTypeMismatchException e) {
        String mensagem = "Valor inválido para '" + e.getName() + "': " + e.getValue() + ".";
        Class<?> tipo = e.getRequiredType();
        if (tipo != null && tipo.isEnum()) {
            mensagem += " Valores aceitos: " + Arrays.toString(tipo.getEnumConstants()) + ".";
        }
        return resposta(HttpStatus.BAD_REQUEST, e, mensagem);
    }

    // Rota que não existe, ex.: POST /jogo/1/avancar (sem a direção)
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErroResponse> rotaInexistente(NoResourceFoundException e, HttpServletRequest requisicao) {
        return resposta(HttpStatus.NOT_FOUND, e,
            "Rota não encontrada: " + requisicao.getMethod() + " " + requisicao.getRequestURI() + ".");
    }

    // Ex.: GET /jogo/1/atacar (as ações do jogo usam POST)
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErroResponse> metodoNaoPermitido(HttpRequestMethodNotSupportedException e) {
        String aceitos = e.getSupportedMethods() == null ? "" : " Use " + String.join(" ou ", e.getSupportedMethods()) + ".";
        return resposta(HttpStatus.METHOD_NOT_ALLOWED, e, "Método " + e.getMethod() + " não é aceito nesta rota." + aceitos);
    }

    // Corpo enviado em outro formato que não JSON
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErroResponse> formatoNaoSuportado(HttpMediaTypeNotSupportedException e) {
        return resposta(HttpStatus.UNSUPPORTED_MEDIA_TYPE, e,
            "Envie o corpo em JSON (cabeçalho Content-Type: application/json).");
    }

    // O cliente não aceita JSON (ex.: Accept: application/xml): não há corpo que ele entenda
    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<Void> formatoNaoAceito(HttpMediaTypeNotAcceptableException e) {
        return ResponseEntity.status(HttpStatus.NOT_ACCEPTABLE).build();
    }

    // Qualquer outro erro: mantém o status do Spring quando ele existe, senão 500
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErroResponse> erroInesperado(Exception e) {
        if (e instanceof org.springframework.web.ErrorResponse erroDoSpring) {
            HttpStatusCode status = erroDoSpring.getStatusCode();
            return ResponseEntity.status(status).body(ErroResponse.de(e, "Requisição inválida (HTTP " + status.value() + ")."));
        }
        LOG.error("Erro inesperado na API", e);
        return resposta(HttpStatus.INTERNAL_SERVER_ERROR, e, "Erro inesperado no servidor.");
    }

    private ResponseEntity<ErroResponse> resposta(HttpStatus status, Exception e, String mensagem) {
        return ResponseEntity.status(status).body(ErroResponse.de(e, mensagem));
    }
}
