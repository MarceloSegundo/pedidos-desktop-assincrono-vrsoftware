package br.com.pedidos.backend.messaging;

import br.com.pedidos.backend.config.FilasProperties;
import br.com.pedidos.backend.exception.PublicacaoException;
import br.com.pedidos.backend.model.Pedido;
import br.com.pedidos.backend.model.SituacaoPedido;
import br.com.pedidos.backend.model.StatusPedido;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Publica mensagens e só retorna depois que o broker confirma o recebimento. */
@Component
public class PedidoPublisher {

    /** Na exchange padrão, a routing key é o próprio nome da fila. */
    private static final String EXCHANGE_PADRAO = "";

    private final RabbitTemplate rabbitTemplate;
    private final FilasProperties filas;
    private final Duration timeout;

    public PedidoPublisher(RabbitTemplate rabbitTemplate, FilasProperties filas,
                           @Value("${pedidos.publicacao.timeout}") Duration timeout) {
        this.rabbitTemplate = rabbitTemplate;
        this.filas = filas;
        this.timeout = timeout;
    }

    public void publicarPedido(Pedido pedido) {
        publicar(filas.entrada(), pedido);
    }

    public void publicarStatus(StatusPedido status) {
        String fila = status.getStatus() == SituacaoPedido.SUCESSO
                ? filas.statusSucesso()
                : filas.statusFalha();
        publicar(fila, status);
    }

    private void publicar(String fila, Object mensagem) {
        CorrelationData correlacao = new CorrelationData(UUID.randomUUID().toString());
        try {
            rabbitTemplate.convertAndSend(EXCHANGE_PADRAO, fila, mensagem, correlacao);
            CorrelationData.Confirm confirmacao =
                    correlacao.getFuture().get(timeout.toMillis(), TimeUnit.MILLISECONDS);
            verificarEntrega(fila, correlacao, confirmacao);
        } catch (AmqpException | ExecutionException e) {
            throw new PublicacaoException("Falha ao publicar na fila " + fila, e);
        } catch (TimeoutException e) {
            throw new PublicacaoException("O broker não confirmou a publicação na fila " + fila, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new PublicacaoException("Publicação interrompida na fila " + fila, e);
        }
    }

    private void verificarEntrega(String fila, CorrelationData correlacao, CorrelationData.Confirm confirmacao) {
        if (!confirmacao.isAck()) {
            throw new PublicacaoException(
                    "O broker recusou a mensagem para a fila " + fila + ": " + confirmacao.getReason(), null);
        }
        if (correlacao.getReturned() != null) {
            throw new PublicacaoException("A fila " + fila + " não existe no broker", null);
        }
    }
}
