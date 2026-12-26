package br.com.pedidos.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import br.com.pedidos.backend.exception.PedidoDuplicadoException;
import br.com.pedidos.backend.exception.PedidoNaoEncontradoException;
import br.com.pedidos.backend.exception.PublicacaoException;
import br.com.pedidos.backend.messaging.PedidoPublisher;
import br.com.pedidos.backend.model.Pedido;
import br.com.pedidos.backend.model.SituacaoPedido;
import br.com.pedidos.backend.repository.StatusPedidoRepository;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PedidoServiceTest {

    @Mock
    private PedidoPublisher publisher;

    private final StatusPedidoRepository repository = new StatusPedidoRepository();
    private final Pedido pedido = new Pedido(UUID.randomUUID(), "Teclado", 2, LocalDateTime.now());

    private PedidoService service;

    @BeforeEach
    void criarService() {
        service = new PedidoService(repository, publisher);
    }

    @Test
    void registraAntesDePublicar() {
        doAnswer(chamada -> {
            assertThat(repository.buscar(pedido.getId())).contains(SituacaoPedido.RECEBIDO);
            return null;
        }).when(publisher).publicarPedido(pedido);

        service.receber(pedido);

        verify(publisher).publicarPedido(pedido);
        assertThat(service.consultar(pedido.getId())).isEqualTo(SituacaoPedido.RECEBIDO);
    }

    @Test
    void desfazRegistroQuandoPublicacaoFalha() {
        doThrow(new PublicacaoException("fora", null)).when(publisher).publicarPedido(pedido);

        assertThatThrownBy(() -> service.receber(pedido)).isInstanceOf(PublicacaoException.class);

        assertThat(repository.buscar(pedido.getId())).isEmpty();
    }

    /** A confirmação pode se perder depois de a mensagem ter chegado ao consumidor. */
    @Test
    void naoDesfazRegistroSeConsumidorJaComecou() {
        doAnswer(chamada -> {
            repository.atualizar(pedido.getId(), SituacaoPedido.PROCESSANDO);
            throw new PublicacaoException("sem confirmação", null);
        }).when(publisher).publicarPedido(pedido);

        assertThatThrownBy(() -> service.receber(pedido)).isInstanceOf(PublicacaoException.class);

        assertThat(repository.buscar(pedido.getId())).contains(SituacaoPedido.PROCESSANDO);
    }

    @Test
    void rejeitaIdRepetido() {
        service.receber(pedido);

        assertThatThrownBy(() -> service.receber(pedido)).isInstanceOf(PedidoDuplicadoException.class);

        verify(publisher, times(1)).publicarPedido(pedido);
    }

    @Test
    void consultaDeIdDesconhecidoFalha() {
        assertThatThrownBy(() -> service.consultar(UUID.randomUUID()))
                .isInstanceOf(PedidoNaoEncontradoException.class);
    }
}
