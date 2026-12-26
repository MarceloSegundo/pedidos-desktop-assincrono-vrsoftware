package br.com.pedidos.backend.processing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.pedidos.backend.exception.ExcecaoDeProcessamento;
import br.com.pedidos.backend.model.Pedido;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ProcessadorPedidoTest {

    private final Pedido pedido = new Pedido(UUID.randomUUID(), "Teclado", 2, LocalDateTime.now());
    private final List<Long> pausas = new ArrayList<>();

    @Test
    void falhaAbaixoDeVintePorCento() {
        assertThatThrownBy(() -> processador(0.0, 0.19).processar(pedido))
                .isInstanceOf(ExcecaoDeProcessamento.class);
    }

    @Test
    void concluiAPartirDeVintePorCento() {
        assertThatCode(() -> processador(0.0, 0.2).processar(pedido)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @CsvSource({"0.0, 1000", "0.5, 2000"})
    void aguardaEntreUmETresSegundos(double sorteio, long pausaEsperada) {
        processador(sorteio, 0.9).processar(pedido);

        assertThat(pausas).containsExactly(pausaEsperada);
    }

    @Test
    void interrupcaoViraFalhaEMantemSinalNaThread() {
        ProcessadorPedido processador = new ProcessadorPedido(() -> 0.9, ms -> {
            throw new InterruptedException();
        });

        assertThatThrownBy(() -> processador.processar(pedido)).isInstanceOf(ExcecaoDeProcessamento.class);

        assertThat(Thread.interrupted()).isTrue();
    }

    /** O primeiro sorteio define a duração; o segundo, se o processamento falha. */
    private ProcessadorPedido processador(Double... sorteios) {
        Iterator<Double> sequencia = Arrays.asList(sorteios).iterator();
        return new ProcessadorPedido(sequencia::next, pausas::add);
    }
}
