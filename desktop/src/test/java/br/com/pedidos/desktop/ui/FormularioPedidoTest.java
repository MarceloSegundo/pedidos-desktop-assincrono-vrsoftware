package br.com.pedidos.desktop.ui;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.pedidos.desktop.model.Pedido;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FormularioPedidoTest {

    @Test
    void criaPedidoComIdEData() throws Exception {
        Pedido pedido = FormularioPedido.criarPedido(" Teclado ", " 2 ");

        assertThat(pedido.getProduto()).isEqualTo("Teclado");
        assertThat(pedido.getQuantidade()).isEqualTo(2);
        assertThat(pedido.getId()).isNotNull();
        assertThat(pedido.getDataCriacao()).isNotNull();
    }

    @Test
    void rejeitaProdutoVazio() {
        assertThatThrownBy(() -> FormularioPedido.criarPedido("  ", "2"))
                .isInstanceOf(EntradaInvalidaException.class)
                .hasMessage("Informe o produto.");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "0", "-1", "1.5", "99999999999"})
    void rejeitaQuantidadeInvalida(String quantidade) {
        assertThatThrownBy(() -> FormularioPedido.criarPedido("Teclado", quantidade))
                .isInstanceOf(EntradaInvalidaException.class)
                .hasMessage("Informe uma quantidade inteira maior que zero.");
    }
}
