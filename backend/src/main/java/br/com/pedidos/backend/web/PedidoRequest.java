package br.com.pedidos.backend.web;

import br.com.pedidos.backend.model.Pedido;
import java.time.LocalDateTime;
import java.util.UUID;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;

/** Corpo do POST de pedidos, com as regras de validação da API. */
public class PedidoRequest {

    @NotNull(message = "id é obrigatório")
    private final UUID id;

    @NotBlank(message = "produto não pode ser vazio")
    private final String produto;

    @Positive(message = "quantidade deve ser maior que zero")
    private final int quantidade;

    @NotNull(message = "dataCriacao é obrigatória")
    private final LocalDateTime dataCriacao;

    public PedidoRequest(UUID id, String produto, int quantidade, LocalDateTime dataCriacao) {
        this.id = id;
        this.produto = produto;
        this.quantidade = quantidade;
        this.dataCriacao = dataCriacao;
    }

    public Pedido paraPedido() {
        return new Pedido(id, produto, quantidade, dataCriacao);
    }
}
