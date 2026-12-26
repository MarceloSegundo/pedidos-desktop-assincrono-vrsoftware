package br.com.pedidos.backend.web;

import br.com.pedidos.backend.exception.PedidoDuplicadoException;
import br.com.pedidos.backend.exception.PedidoNaoEncontradoException;
import br.com.pedidos.backend.exception.PublicacaoException;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Converte exceções em respostas HTTP, sempre no formato de {@link ErroResponse}. */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(PedidoDuplicadoException.class)
    public ResponseEntity<Object> tratarDuplicado(PedidoDuplicadoException e) {
        log.warn(e.getMessage());
        return erro(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(PedidoNaoEncontradoException.class)
    public ResponseEntity<Object> tratarNaoEncontrado(PedidoNaoEncontradoException e) {
        log.warn(e.getMessage());
        return erro(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(PublicacaoException.class)
    public ResponseEntity<Object> tratarFalhaDePublicacao(PublicacaoException e) {
        log.error("Pedido não publicado", e);
        return erro(HttpStatus.SERVICE_UNAVAILABLE,
                "Serviço de mensageria indisponível. Tente novamente em instantes.");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> tratarErroInesperado(Exception e) {
        log.error("Erro inesperado", e);
        return erro(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException e, HttpHeaders headers, HttpStatus status, WebRequest request) {
        String mensagem = e.getBindingResult().getAllErrors().stream()
                .map(DefaultMessageSourceResolvable::getDefaultMessage)
                .sorted()
                .collect(Collectors.joining("; "));
        log.warn("Requisição inválida: {}", mensagem);
        return erro(status, mensagem);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException e, HttpHeaders headers, HttpStatus status, WebRequest request) {
        log.warn("Corpo da requisição ilegível: {}", TextoParaLog.semQuebraDeLinha(e.getMessage()));
        return erro(status, "JSON inválido");
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException e, HttpHeaders headers, HttpStatus status, WebRequest request) {
        String campo = e instanceof MethodArgumentTypeMismatchException
                ? ((MethodArgumentTypeMismatchException) e).getName()
                : e.getPropertyName();
        return erro(status, "Valor inválido para " + campo);
    }

    /** Demais erros tratados pelo Spring, como método HTTP não suportado. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception e, Object body, HttpHeaders headers, HttpStatus status, WebRequest request) {
        return new ResponseEntity<>(new ErroResponse(status.value(), status.getReasonPhrase()), headers, status);
    }

    private static ResponseEntity<Object> erro(HttpStatus status, String mensagem) {
        return ResponseEntity.status(status).body(new ErroResponse(status.value(), mensagem));
    }
}
