package br.com.pedidos.desktop.api;

/** Falha na comunicação com o backend. A mensagem sempre pode ser exibida ao usuário. */
public class ApiException extends Exception {

    public enum Tipo {
        SERVIDOR_OFFLINE,
        PEDIDO_RECUSADO,
        NAO_ENCONTRADO,
        ERRO_SERVIDOR
    }

    private final Tipo tipo;

    public ApiException(Tipo tipo, String mensagem) {
        this(tipo, mensagem, null);
    }

    public ApiException(Tipo tipo, String mensagem, Throwable causa) {
        super(mensagem, causa);
        this.tipo = tipo;
    }

    public Tipo getTipo() {
        return tipo;
    }
}
