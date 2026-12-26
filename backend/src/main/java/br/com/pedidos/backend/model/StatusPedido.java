package br.com.pedidos.backend.model;

import java.time.LocalDateTime;
import java.util.UUID;

/** Resultado do processamento de um pedido, publicado nas filas de status. */
public class StatusPedido {

    private final UUID idPedido;
    private final SituacaoPedido status;
    private final LocalDateTime dataProcessamento;
    private final String mensagemErro;

    private StatusPedido(UUID idPedido, SituacaoPedido status,
                         LocalDateTime dataProcessamento, String mensagemErro) {
        this.idPedido = idPedido;
        this.status = status;
        this.dataProcessamento = dataProcessamento;
        this.mensagemErro = mensagemErro;
    }

    public static StatusPedido sucesso(UUID idPedido, LocalDateTime dataProcessamento) {
        return new StatusPedido(idPedido, SituacaoPedido.SUCESSO, dataProcessamento, null);
    }

    public static StatusPedido falha(UUID idPedido, String mensagemErro) {
        return new StatusPedido(idPedido, SituacaoPedido.FALHA, null, mensagemErro);
    }

    public UUID getIdPedido() {
        return idPedido;
    }

    public SituacaoPedido getStatus() {
        return status;
    }

    public LocalDateTime getDataProcessamento() {
        return dataProcessamento;
    }

    public String getMensagemErro() {
        return mensagemErro;
    }
}
