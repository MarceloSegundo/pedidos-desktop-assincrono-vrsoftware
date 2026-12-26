package br.com.pedidos.backend.web;

import br.com.pedidos.backend.model.SituacaoPedido;
import java.util.UUID;

public class StatusResponse {

    private final UUID id;
    private final SituacaoPedido status;

    public StatusResponse(UUID id, SituacaoPedido status) {
        this.id = id;
        this.status = status;
    }

    public UUID getId() {
        return id;
    }

    public SituacaoPedido getStatus() {
        return status;
    }
}
