package br.com.pedidos.backend.web;

/** Formato único de erro da API. */
public class ErroResponse {

    private final int status;
    private final String mensagem;

    public ErroResponse(int status, String mensagem) {
        this.status = status;
        this.mensagem = mensagem;
    }

    public int getStatus() {
        return status;
    }

    public String getMensagem() {
        return mensagem;
    }
}
