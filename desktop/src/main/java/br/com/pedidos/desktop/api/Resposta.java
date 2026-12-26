package br.com.pedidos.desktop.api;

/** Status e corpo de uma resposta HTTP já lida por completo. */
class Resposta {

    private final int status;
    private final String corpo;

    Resposta(int status, String corpo) {
        this.status = status;
        this.corpo = corpo;
    }

    int getStatus() {
        return status;
    }

    String getCorpo() {
        return corpo;
    }
}
