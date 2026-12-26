package br.com.pedidos.backend.exception;

import java.util.UUID;

public class PedidoDuplicadoException extends RuntimeException {

    public PedidoDuplicadoException(UUID id) {
        super("Já existe um pedido com o id " + id);
    }
}
