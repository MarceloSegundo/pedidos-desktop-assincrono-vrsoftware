package br.com.pedidos.backend.messaging;

import br.com.pedidos.backend.exception.ExcecaoDeProcessamento;
import br.com.pedidos.backend.exception.PublicacaoException;
import br.com.pedidos.backend.model.Pedido;
import br.com.pedidos.backend.model.SituacaoPedido;
import br.com.pedidos.backend.model.StatusPedido;
import br.com.pedidos.backend.processing.ProcessadorPedido;
import br.com.pedidos.backend.repository.StatusPedidoRepository;
import java.time.LocalDateTime;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/** Processa os pedidos da fila de entrada e publica o resultado. */
@Component
public class PedidoConsumer {

    private static final Logger log = LoggerFactory.getLogger(PedidoConsumer.class);

    private final ProcessadorPedido processador;
    private final PedidoPublisher publisher;
    private final StatusPedidoRepository repository;

    public PedidoConsumer(ProcessadorPedido processador, PedidoPublisher publisher,
                          StatusPedidoRepository repository) {
        this.processador = processador;
        this.publisher = publisher;
        this.repository = repository;
    }

    /** Lançar {@link AmqpRejectAndDontRequeueException} faz o broker mover a mensagem para a DLQ. */
    @RabbitListener(queues = "#{filaEntrada.name}")
    public void consumir(Pedido pedido) {
        UUID id = pedido.getId();
        if (id == null) {
            log.warn("Mensagem rejeitada: pedido sem id");
            throw new AmqpRejectAndDontRequeueException("Pedido sem id");
        }
        log.info("Pedido {}: inicio do processamento", id);
        repository.atualizar(id, SituacaoPedido.PROCESSANDO);
        try {
            processador.processar(pedido);
            publisher.publicarStatus(StatusPedido.sucesso(id, LocalDateTime.now()));
        } catch (ExcecaoDeProcessamento e) {
            throw rejeitar(id, e.getMessage(), e);
        } catch (RuntimeException e) {
            log.error("Pedido {}: erro inesperado", id, e);
            throw rejeitar(id, "Erro inesperado no processamento", e);
        }
        repository.atualizar(id, SituacaoPedido.SUCESSO);
        log.info("Pedido {}: fim do processamento com sucesso", id);
    }

    /**
     * A falha só é gravada depois de publicada. Se o broker caiu, a rejeição também não chega a ele,
     * e o pedido será entregue de novo e poderá terminar com sucesso.
     */
    private AmqpRejectAndDontRequeueException rejeitar(UUID id, String mensagemErro, RuntimeException causa) {
        try {
            publisher.publicarStatus(StatusPedido.falha(id, mensagemErro));
            repository.atualizar(id, SituacaoPedido.FALHA);
        } catch (PublicacaoException e) {
            log.error("Pedido {}: status de falha nao publicado", id, e);
        }
        log.warn("Pedido {}: fim do processamento com falha: {}", id, mensagemErro);
        return new AmqpRejectAndDontRequeueException(mensagemErro, causa);
    }
}
