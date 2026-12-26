package br.com.pedidos.desktop.ui;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;

import br.com.pedidos.desktop.api.ApiException;
import br.com.pedidos.desktop.api.PedidoApiClient;
import br.com.pedidos.desktop.model.Pedido;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EnvioPedidoWorkerTest {

    private static final String ACEITO = "aceito";

    private final Pedido pedido = new Pedido(UUID.randomUUID(), "Teclado", 2, LocalDateTime.now());
    private final BlockingQueue<String> avisos = new LinkedBlockingQueue<>();
    private final AtomicBoolean avisoForaDaEdt = new AtomicBoolean();

    @Mock
    private PedidoApiClient api;

    @Test
    void enviaForaDaEdtEAvisaNaEdt() throws Exception {
        AtomicBoolean envioNaEdt = new AtomicBoolean();
        doAnswer(chamada -> {
            envioNaEdt.set(SwingUtilities.isEventDispatchThread());
            return null;
        }).when(api).enviar(pedido);

        assertThat(executar()).isEqualTo(ACEITO);

        assertThat(envioNaEdt).isFalse();
        assertThat(avisoForaDaEdt).isFalse();
        assertThat(avisos).isEmpty();
    }

    @Test
    void avisaMensagemAmigavelQuandoFalha() throws Exception {
        doThrow(new ApiException(ApiException.Tipo.PEDIDO_RECUSADO, "motivo do servidor"))
                .when(api).enviar(pedido);

        assertThat(executar()).isEqualTo("motivo do servidor");

        assertThat(avisoForaDaEdt).isFalse();
        assertThat(avisos).isEmpty();
    }

    @Test
    void erroInesperadoTemMensagemGenerica() throws Exception {
        doThrow(new IllegalStateException("detalhe interno")).when(api).enviar(pedido);

        assertThat(executar()).isEqualTo("Erro inesperado ao enviar o pedido.");
    }

    private String executar() throws InterruptedException {
        new EnvioPedidoWorker(api, pedido, () -> avisar(ACEITO), this::avisar).execute();
        return avisos.poll(5, TimeUnit.SECONDS);
    }

    private void avisar(String aviso) {
        if (!SwingUtilities.isEventDispatchThread()) {
            avisoForaDaEdt.set(true);
        }
        avisos.add(aviso);
    }
}
