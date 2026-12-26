package br.com.pedidos.backend.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Queue;

class RabbitConfigTest {

    private final FilasProperties filas = new FilasProperties("teste");

    @Test
    void filaDeEntradaEncaminhaRejeitadosParaDlq() {
        Queue fila = new RabbitConfig().filaEntrada(filas);

        assertThat(fila.getName()).isEqualTo("pedidos.entrada.teste");
        assertThat(fila.isDurable()).isTrue();
        assertThat(fila.getArguments())
                .containsEntry("x-dead-letter-exchange", "")
                .containsEntry("x-dead-letter-routing-key", "pedidos.entrada.teste.dlq");
    }

    @Test
    void nomesDasFilasUsamOSufixo() {
        assertThat(filas.dlq()).isEqualTo("pedidos.entrada.teste.dlq");
        assertThat(filas.statusSucesso()).isEqualTo("pedidos.status.sucesso.teste");
        assertThat(filas.statusFalha()).isEqualTo("pedidos.status.falha.teste");
    }
}
