package br.com.pedidos.backend.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import br.com.pedidos.backend.exception.ExcecaoDeProcessamento;
import br.com.pedidos.backend.exception.PublicacaoException;
import br.com.pedidos.backend.model.Pedido;
import br.com.pedidos.backend.model.SituacaoPedido;
import br.com.pedidos.backend.model.StatusPedido;
import br.com.pedidos.backend.processing.ProcessadorPedido;
import br.com.pedidos.backend.repository.StatusPedidoRepository;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;

@ExtendWith(MockitoExtension.class)
class PedidoConsumerTest {

    @Mock
    private ProcessadorPedido processador;

    @Mock
    private PedidoPublisher publisher;

    private final StatusPedidoRepository repository = new StatusPedidoRepository();
    private final Pedido pedido = new Pedido(UUID.randomUUID(), "Teclado", 2, LocalDateTime.now());

    private PedidoConsumer consumer;

    @BeforeEach
    void criarConsumer() {
        consumer = new PedidoConsumer(processador, publisher, repository);
    }

    @Test
    void marcaComoProcessandoDuranteOProcessamento() {
        doAnswer(chamada -> {
            assertThat(repository.buscar(pedido.getId())).contains(SituacaoPedido.PROCESSANDO);
            return null;
        }).when(processador).processar(pedido);

        consumer.consumir(pedido);

        verify(processador).processar(pedido);
    }

    @Test
    void sucessoPublicaStatusEAtualizaMemoria() {
        consumer.consumir(pedido);

        verify(publisher).publicarStatus(argThat(s -> s.getStatus() == SituacaoPedido.SUCESSO
                && s.getIdPedido().equals(pedido.getId())
                && s.getDataProcessamento() != null));
        assertThat(repository.buscar(pedido.getId())).contains(SituacaoPedido.SUCESSO);
    }

    @Test
    void falhaPublicaStatusERejeitaParaDlq() {
        doThrow(new ExcecaoDeProcessamento("falha simulada")).when(processador).processar(pedido);

        verificarRejeicao(pedido);

        verify(publisher).publicarStatus(argThat(s -> s.getStatus() == SituacaoPedido.FALHA
                && s.getIdPedido().equals(pedido.getId())
                && "falha simulada".equals(s.getMensagemErro())));
        assertThat(repository.buscar(pedido.getId())).contains(SituacaoPedido.FALHA);
    }

    @Test
    void erroInesperadoNaoExpoeDetalhes() {
        doThrow(new IllegalStateException("detalhe interno")).when(processador).processar(pedido);

        verificarRejeicao(pedido);

        verify(publisher).publicarStatus(argThat(s -> s.getStatus() == SituacaoPedido.FALHA
                && "Erro inesperado no processamento".equals(s.getMensagemErro())));
    }

    /** Sem conexão, a rejeição também não chega ao broker, que entrega o pedido de novo. */
    @Test
    void naoGravaFalhaSemConseguirPublicarOAviso() {
        doThrow(new ExcecaoDeProcessamento("falha simulada")).when(processador).processar(pedido);
        doThrow(new PublicacaoException("fora", null)).when(publisher).publicarStatus(any(StatusPedido.class));

        verificarRejeicao(pedido);

        assertThat(repository.buscar(pedido.getId())).contains(SituacaoPedido.PROCESSANDO);
    }

    @Test
    void erroAoPublicarSucessoViraFalha() {
        doAnswer(chamada -> {
            StatusPedido status = chamada.getArgument(0);
            if (status.getStatus() == SituacaoPedido.SUCESSO) {
                throw new PublicacaoException("fora", null);
            }
            return null;
        }).when(publisher).publicarStatus(any(StatusPedido.class));

        verificarRejeicao(pedido);

        assertThat(repository.buscar(pedido.getId())).contains(SituacaoPedido.FALHA);
    }

    @Test
    void rejeitaPedidoSemId() {
        verificarRejeicao(new Pedido(null, "Teclado", 2, LocalDateTime.now()));

        verifyNoInteractions(processador, publisher);
    }

    private void verificarRejeicao(Pedido rejeitado) {
        assertThatThrownBy(() -> consumer.consumir(rejeitado))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class);
    }
}
