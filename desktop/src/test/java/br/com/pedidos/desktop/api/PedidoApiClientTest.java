package br.com.pedidos.desktop.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import br.com.pedidos.desktop.model.Pedido;
import br.com.pedidos.desktop.model.SituacaoPedido;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.UUID;
import okhttp3.HttpUrl;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PedidoApiClientTest {

    private final Pedido pedido =
            new Pedido(UUID.randomUUID(), "Teclado", 2, LocalDateTime.of(2026, 12, 26, 10, 30));

    private MockWebServer servidor;
    private PedidoApiClient cliente;

    @BeforeEach
    void iniciarServidor() throws IOException {
        servidor = new MockWebServer();
        servidor.start();
        cliente = new PedidoApiClient(servidor.url(""));
    }

    @AfterEach
    void pararServidor() throws IOException {
        servidor.shutdown();
    }

    @Test
    void enviaPedidoEmJson() throws Exception {
        responder(202, "{\"id\":\"" + pedido.getId() + "\"}");

        cliente.enviar(pedido);

        RecordedRequest requisicao = servidor.takeRequest();
        assertThat(requisicao.getMethod()).isEqualTo("POST");
        assertThat(requisicao.getPath()).isEqualTo("/api/pedidos");
        assertThat(requisicao.getHeader("Content-Type")).startsWith("application/json");
        JsonNode corpo = new ObjectMapper().readTree(requisicao.getBody().readUtf8());
        assertThat(corpo.get("id").asText()).isEqualTo(pedido.getId().toString());
        assertThat(corpo.get("produto").asText()).isEqualTo("Teclado");
        assertThat(corpo.get("quantidade").asInt()).isEqualTo(2);
        assertThat(corpo.get("dataCriacao").asText()).isEqualTo("2026-12-26T10:30:00");
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 409})
    void mostraMotivoDaRecusa(int status) {
        responder(status, "{\"status\":" + status + ",\"mensagem\":\"motivo do servidor\"}");

        verificarErro(() -> cliente.enviar(pedido), ApiException.Tipo.PEDIDO_RECUSADO, "motivo do servidor");
    }

    @Test
    void informaBrokerIndisponivel() {
        responder(503, "{\"status\":503,\"mensagem\":\"Serviço de mensageria indisponível.\"}");

        verificarErro(() -> cliente.enviar(pedido),
                ApiException.Tipo.ERRO_SERVIDOR, "Serviço de mensageria indisponível.");
    }

    @Test
    void consultaStatus() throws Exception {
        responder(200, "{\"id\":\"" + pedido.getId() + "\",\"status\":\"PROCESSANDO\"}");

        assertThat(cliente.consultarStatus(pedido.getId())).isEqualTo(SituacaoPedido.PROCESSANDO);

        RecordedRequest requisicao = servidor.takeRequest();
        assertThat(requisicao.getMethod()).isEqualTo("GET");
        assertThat(requisicao.getPath()).isEqualTo("/api/pedidos/status/" + pedido.getId());
    }

    @Test
    void informaPedidoNaoEncontrado() {
        responder(404, "{\"status\":404,\"mensagem\":\"Pedido não encontrado\"}");

        verificarErro(() -> cliente.consultarStatus(pedido.getId()),
                ApiException.Tipo.NAO_ENCONTRADO, "Pedido não encontrado");
    }

    @Test
    void informaServidorOffline() throws IOException {
        servidor.shutdown();

        verificarErro(() -> cliente.enviar(pedido), ApiException.Tipo.SERVIDOR_OFFLINE,
                "Não foi possível obter resposta do servidor. Verifique se ele está no ar e tente novamente.");
    }

    /** Acontece quando outro programa está usando a porta do backend. */
    @ParameterizedTest
    @ValueSource(ints = {200, 404, 500})
    void trataRespostaQueNaoEJson(int status) {
        responder(status, "<html>outra aplicação</html>");
        responder(status, "<html>outra aplicação</html>");
        String mensagem = "O servidor respondeu de forma inesperada. Verifique o endereço configurado.";

        verificarErro(() -> cliente.enviar(pedido), ApiException.Tipo.ERRO_SERVIDOR, mensagem);
        verificarErro(() -> cliente.consultarStatus(pedido.getId()), ApiException.Tipo.ERRO_SERVIDOR, mensagem);
    }

    @Test
    void trataStatusDesconhecido() {
        responder(200, "{\"status\":\"CANCELADO\"}");

        verificarErro(() -> cliente.consultarStatus(pedido.getId()), ApiException.Tipo.ERRO_SERVIDOR,
                "O servidor respondeu de forma inesperada. Verifique o endereço configurado.");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "/"})
    void aceitaUrlComOuSemBarraFinal(String fim) throws Exception {
        responder(202, "{}");
        HttpUrl url = HttpUrl.get("http://" + servidor.getHostName() + ":" + servidor.getPort() + fim);

        new PedidoApiClient(url).enviar(pedido);

        assertThat(servidor.takeRequest().getPath()).isEqualTo("/api/pedidos");
    }

    private void responder(int status, String corpo) {
        servidor.enqueue(new MockResponse().setResponseCode(status).setBody(corpo));
    }

    private static void verificarErro(ThrowingCallable chamada, ApiException.Tipo tipo, String mensagem) {
        ApiException erro = catchThrowableOfType(chamada, ApiException.class);
        assertThat(erro).isNotNull();
        assertThat(erro.getTipo()).isEqualTo(tipo);
        assertThat(erro).hasMessage(mensagem);
    }
}
