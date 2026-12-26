package br.com.pedidos.desktop.ui;

import br.com.pedidos.desktop.model.Pedido;
import java.time.LocalDateTime;
import java.util.UUID;

/** Converte os textos digitados na tela em um pedido válido. */
public final class FormularioPedido {

    private FormularioPedido() {
    }

    public static Pedido criarPedido(String produto, String quantidade) throws EntradaInvalidaException {
        String nome = produto.trim();
        if (nome.isEmpty()) {
            throw new EntradaInvalidaException("Informe o produto.");
        }
        return new Pedido(UUID.randomUUID(), nome, lerQuantidade(quantidade), LocalDateTime.now());
    }

    private static int lerQuantidade(String texto) throws EntradaInvalidaException {
        int quantidade;
        try {
            quantidade = Integer.parseInt(texto.trim());
        } catch (NumberFormatException e) {
            quantidade = 0;
        }
        if (quantidade <= 0) {
            throw new EntradaInvalidaException("Informe uma quantidade inteira maior que zero.");
        }
        return quantidade;
    }
}
