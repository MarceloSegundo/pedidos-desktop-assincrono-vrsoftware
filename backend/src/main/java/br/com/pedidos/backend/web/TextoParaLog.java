package br.com.pedidos.backend.web;

/** Prepara textos enviados pelo cliente para serem escritos no log. */
final class TextoParaLog {

    private TextoParaLog() {
    }

    /** Impede que o cliente crie linhas falsas no log. */
    static String semQuebraDeLinha(String texto) {
        return texto.replaceAll("[\\r\\n]", "_");
    }
}
