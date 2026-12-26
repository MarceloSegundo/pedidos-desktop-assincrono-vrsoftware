package br.com.pedidos.desktop.ui;

/** Dado digitado incorretamente. A mensagem é exibida ao usuário. */
public class EntradaInvalidaException extends Exception {

    public EntradaInvalidaException(String mensagem) {
        super(mensagem);
    }
}
