package br.com.pedidos.backend.exception;

/** A mensagem não foi publicada, ou o broker não confirmou o recebimento. */
public class PublicacaoException extends RuntimeException {

    public PublicacaoException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
