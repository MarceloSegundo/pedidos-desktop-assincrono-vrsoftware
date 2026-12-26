package br.com.pedidos.backend.service;

import br.com.pedidos.backend.exception.PedidoDuplicadoException;
import br.com.pedidos.backend.exception.PedidoNaoEncontradoException;
import br.com.pedidos.backend.exception.PublicacaoException;
import br.com.pedidos.backend.messaging.PedidoPublisher;
import br.com.pedidos.backend.model.Pedido;
import br.com.pedidos.backend.model.SituacaoPedido;
import br.com.pedidos.backend.repository.StatusPedidoRepository;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class PedidoService {

    private static final Logger log = LoggerFactory.getLogger(PedidoService.class);

    private final StatusPedidoRepository repository;
    private final PedidoPublisher publisher;

    public PedidoService(StatusPedidoRepository repository, PedidoPublisher publisher) {
        this.repository = repository;
        this.publisher = publisher;
    }

    /**
     * Registra o pedido antes de publicá-lo, pois o consumidor pode começar a processá-lo
     * antes de este método terminar.
     */
    public void receber(Pedido pedido) {
        UUID id = pedido.getId();
        if (!repository.registrar(id)) {
            throw new PedidoDuplicadoException(id);
        }
        try {
            publisher.publicarPedido(pedido);
        } catch (PublicacaoException e) {
            repository.desfazerRegistro(id);
            throw e;
        }
        log.info("Pedido {} recebido e publicado", id);
    }

    public SituacaoPedido consultar(UUID id) {
        return repository.buscar(id).orElseThrow(() -> new PedidoNaoEncontradoException(id));
    }
}
