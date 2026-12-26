package br.com.pedidos.desktop.ui;

import br.com.pedidos.desktop.model.Pedido;

/** Um pedido e o status exibido para ele na tabela. */
class LinhaPedido {

    private final Pedido pedido;
    private String status;

    LinhaPedido(Pedido pedido, String status) {
        this.pedido = pedido;
        this.status = status;
    }

    Pedido getPedido() {
        return pedido;
    }

    String getStatus() {
        return status;
    }

    void setStatus(String status) {
        this.status = status;
    }
}
