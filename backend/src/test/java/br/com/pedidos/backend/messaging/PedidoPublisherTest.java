package br.com.pedidos.backend.messaging;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import br.com.pedidos.backend.config.FilasProperties;
import br.com.pedidos.backend.exception.PublicacaoException;
import br.com.pedidos.backend.model.Pedido;
import br.com.pedidos.backend.model.StatusPedido;
import java.net.ConnectException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.ReturnedMessage;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

@ExtendWith(MockitoExtension.class)
class PedidoPublisherTest {

    private static final String EXCHANGE_PADRAO = "";

    @Mock
    private RabbitTemplate rabbitTemplate;

    private PedidoPublisher publisher;

    private final Pedido pedido = new Pedido(UUID.randomUUID(), "Teclado", 2, LocalDateTime.now());

    @BeforeEach
    void criarPublisher() {
        publisher = new PedidoPublisher(rabbitTemplate, new FilasProperties("teste"), Duration.ofMillis(50));
    }

    @Test
    void publicaPedidoNaFilaDeEntrada() {
        brokerResponde(true);

        publisher.publicarPedido(pedido);

        verificarEnvio("pedidos.entrada.teste", pedido);
    }

    @Test
    void publicaStatusDeSucessoNaFilaDeSucesso() {
        brokerResponde(true);
        StatusPedido status = StatusPedido.sucesso(pedido.getId(), LocalDateTime.now());

        publisher.publicarStatus(status);

        verificarEnvio("pedidos.status.sucesso.teste", status);
    }

    @Test
    void publicaStatusDeFalhaNaFilaDeFalha() {
        brokerResponde(true);
        StatusPedido status = StatusPedido.falha(pedido.getId(), "falha simulada");

        publisher.publicarStatus(status);

        verificarEnvio("pedidos.status.falha.teste", status);
    }

    @Test
    void falhaQuandoBrokerRecusa() {
        brokerResponde(false);

        assertThatThrownBy(() -> publisher.publicarPedido(pedido))
                .isInstanceOf(PublicacaoException.class);
    }

    @Test
    void falhaQuandoConfirmacaoNaoChega() {
        assertThatThrownBy(() -> publisher.publicarPedido(pedido))
                .isInstanceOf(PublicacaoException.class);
    }

    @Test
    void falhaQuandoBrokerEstaFora() {
        AmqpConnectException semConexao = new AmqpConnectException(new ConnectException("Connection refused"));
        doThrow(semConexao).when(rabbitTemplate)
                .convertAndSend(anyString(), anyString(), any(Object.class), any(CorrelationData.class));

        assertThatThrownBy(() -> publisher.publicarPedido(pedido))
                .isInstanceOf(PublicacaoException.class)
                .hasCause(semConexao);
    }

    /** O broker confirma mesmo mensagens sem fila de destino; nesse caso, ele também as devolve. */
    @Test
    void falhaQuandoMensagemNaoERoteada() {
        doAnswer(chamada -> {
            CorrelationData correlacao = chamada.getArgument(3);
            correlacao.setReturned(new ReturnedMessage(
                    new Message(new byte[0]), 312, "NO_ROUTE", EXCHANGE_PADRAO, "pedidos.entrada.teste"));
            correlacao.getFuture().set(new CorrelationData.Confirm(true, null));
            return null;
        }).when(rabbitTemplate)
                .convertAndSend(anyString(), anyString(), any(Object.class), any(CorrelationData.class));

        assertThatThrownBy(() -> publisher.publicarPedido(pedido))
                .isInstanceOf(PublicacaoException.class);
    }

    private void brokerResponde(boolean ack) {
        doAnswer(chamada -> {
            CorrelationData correlacao = chamada.getArgument(3);
            correlacao.getFuture().set(new CorrelationData.Confirm(ack, ack ? null : "recusado"));
            return null;
        }).when(rabbitTemplate)
                .convertAndSend(anyString(), anyString(), any(Object.class), any(CorrelationData.class));
    }

    private void verificarEnvio(String fila, Object mensagem) {
        verify(rabbitTemplate).convertAndSend(
                eq(EXCHANGE_PADRAO), eq(fila), eq(mensagem), any(CorrelationData.class));
    }
}
