package br.com.pedidos.backend.repository;

import br.com.pedidos.backend.model.SituacaoPedido;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/** Status dos pedidos em memória, acessado ao mesmo tempo pela API e pelo consumidor. */
@Repository
public class StatusPedidoRepository {

    private final Map<UUID, SituacaoPedido> situacoes = new ConcurrentHashMap<>();

    /** @return {@code false} se já existir um pedido com esse id */
    public boolean registrar(UUID id) {
        return situacoes.putIfAbsent(id, SituacaoPedido.RECEBIDO) == null;
    }

    /** Remove o registro somente se o processamento ainda não começou. */
    public void desfazerRegistro(UUID id) {
        situacoes.remove(id, SituacaoPedido.RECEBIDO);
    }

    public void atualizar(UUID id, SituacaoPedido situacao) {
        situacoes.put(id, situacao);
    }

    public Optional<SituacaoPedido> buscar(UUID id) {
        return Optional.ofNullable(situacoes.get(id));
    }
}
