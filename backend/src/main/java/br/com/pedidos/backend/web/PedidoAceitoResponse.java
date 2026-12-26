package br.com.pedidos.backend.web;

import java.util.UUID;

public class PedidoAceitoResponse {

    private final UUID id;

    public PedidoAceitoResponse(UUID id) {
        this.id = id;
    }

    public UUID getId() {
        return id;
    }
}
