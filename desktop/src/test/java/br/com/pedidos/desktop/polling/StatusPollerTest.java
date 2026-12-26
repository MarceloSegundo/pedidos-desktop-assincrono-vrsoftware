package br.com.pedidos.desktop.polling;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import br.com.pedidos.desktop.api.ApiException;
import br.com.pedidos.desktop.api.PedidoApiClient;
import br.com.pedidos.desktop.model.SituacaoPedido;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class StatusPollerTest {

    private static final int INTERVALO_CURTO_MS = 20;

    private final UUID primeiro = UUID.randomUUID();
    private final UUID segundo = UUID.randomUUID();

    @Mock
    private PedidoApiClient api;

    @Mock
    private StatusListener listener;

    @ParameterizedTest
    @EnumSource(value = SituacaoPedido.class, names = {"SUCESSO", "FALHA"})
    void encerraEmStatusFinal(SituacaoPedido situacao) throws Exception {
        given(api.consultarStatus(primeiro)).willReturn(situacao);

        StatusPoller poller = executarCiclo(primeiro);

        verify(listener).statusAtualizado(primeiro, situacao.name());
        verify(listener).servidorDisponivel();
        assertThat(poller.pendentes()).isEmpty();
    }

    @Test
    void mantemEmProcessamento() throws Exception {
        given(api.consultarStatus(primeiro)).willReturn(SituacaoPedido.PROCESSANDO);

        StatusPoller poller = executarCiclo(primeiro);

        verify(listener).statusAtualizado(primeiro, "PROCESSANDO");
        assertThat(poller.pendentes()).containsExactly(primeiro);
    }

    @Test
    void recebidoNaoMudaTexto() throws Exception {
        given(api.consultarStatus(primeiro)).willReturn(SituacaoPedido.RECEBIDO);

        StatusPoller poller = executarCiclo(primeiro);

        verify(listener, never()).statusAtualizado(any(), anyString());
        assertThat(poller.pendentes()).containsExactly(primeiro);
    }

    /** Após um reinício, o backend perde o status, mas ainda processa os pedidos que estavam na fila. */
    @Test
    void continuaConsultandoQuandoNaoEncontrado() throws Exception {
        given(api.consultarStatus(primeiro)).willThrow(erro(ApiException.Tipo.NAO_ENCONTRADO));

        StatusPoller poller = executarCiclo(primeiro);

        verify(listener).statusAtualizado(primeiro, "NÃO ENCONTRADO");
        assertThat(poller.pendentes()).containsExactly(primeiro);
    }

    @Test
    void interrompeCicloQuandoOffline() throws Exception {
        given(api.consultarStatus(primeiro)).willThrow(erro(ApiException.Tipo.SERVIDOR_OFFLINE));

        StatusPoller poller = executarCiclo(primeiro, segundo);

        verify(api, never()).consultarStatus(segundo);
        verify(listener, times(1)).servidorIndisponivel("mensagem");
        verify(listener, never()).servidorDisponivel();
        assertThat(poller.pendentes()).containsExactly(primeiro, segundo);
    }

    @Test
    void continuaAposErroDeUmPedido() throws Exception {
        given(api.consultarStatus(primeiro)).willThrow(erro(ApiException.Tipo.ERRO_SERVIDOR));
        given(api.consultarStatus(segundo)).willReturn(SituacaoPedido.SUCESSO);

        StatusPoller poller = executarCiclo(primeiro, segundo);

        verify(listener).statusAtualizado(segundo, "SUCESSO");
        verify(listener).servidorIndisponivel("mensagem");
        verify(listener, never()).servidorDisponivel();
        assertThat(poller.pendentes()).containsExactly(primeiro);
    }

    @Test
    void consultaForaDaEdtEAtualizaNaEdt() throws Exception {
        List<Boolean> consultasNaEdt = new CopyOnWriteArrayList<>();
        List<Boolean> avisosNaEdt = new CopyOnWriteArrayList<>();
        willAnswer(chamada -> {
            consultasNaEdt.add(SwingUtilities.isEventDispatchThread());
            return consultasNaEdt.size() < 3 ? SituacaoPedido.PROCESSANDO : SituacaoPedido.SUCESSO;
        }).given(api).consultarStatus(primeiro);
        willAnswer(chamada -> avisosNaEdt.add(SwingUtilities.isEventDispatchThread()))
                .given(listener).statusAtualizado(any(), anyString());
        StatusPoller poller = iniciarNaEdt();

        verify(listener, timeout(5000)).statusAtualizado(primeiro, "SUCESSO");
        poller.parar();
        esperarEdt();

        assertThat(consultasNaEdt).hasSize(3).containsOnly(false);
        assertThat(avisosNaEdt).hasSize(3).containsOnly(true);
    }

    @Test
    void naoSobrepoeCiclos() throws Exception {
        CountDownLatch liberar = new CountDownLatch(1);
        willAnswer(chamada -> {
            liberar.await();
            return SituacaoPedido.SUCESSO;
        }).given(api).consultarStatus(primeiro);
        StatusPoller poller = iniciarNaEdt();
        verify(api, timeout(5000)).consultarStatus(primeiro);

        Thread.sleep(10 * INTERVALO_CURTO_MS);

        verify(api, times(1)).consultarStatus(primeiro);
        liberar.countDown();
        verify(listener, timeout(5000)).statusAtualizado(primeiro, "SUCESSO");
        poller.parar();
    }

    private StatusPoller executarCiclo(UUID... ids) {
        StatusPoller poller = new StatusPoller(api, listener, Runnable::run);
        for (UUID id : ids) {
            poller.acompanhar(id);
        }
        poller.executarCiclo(Collections.unmodifiableList(Arrays.asList(ids)));
        return poller;
    }

    private StatusPoller iniciarNaEdt() throws Exception {
        StatusPoller poller =
                new StatusPoller(api, listener, SwingUtilities::invokeLater, INTERVALO_CURTO_MS);
        SwingUtilities.invokeAndWait(() -> {
            poller.acompanhar(primeiro);
            poller.iniciar();
        });
        return poller;
    }

    /** O Mockito registra a chamada antes de executar a resposta; isto espera a resposta terminar. */
    private static void esperarEdt() throws Exception {
        SwingUtilities.invokeAndWait(() -> { });
    }

    private static ApiException erro(ApiException.Tipo tipo) {
        return new ApiException(tipo, "mensagem");
    }
}
