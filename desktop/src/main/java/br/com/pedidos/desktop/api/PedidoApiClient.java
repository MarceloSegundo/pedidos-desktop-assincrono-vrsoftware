package br.com.pedidos.desktop.api;

import br.com.pedidos.desktop.model.Pedido;
import br.com.pedidos.desktop.model.SituacaoPedido;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.io.IOException;
import java.time.Duration;
import java.util.UUID;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Acesso HTTP ao backend. Os métodos bloqueiam e não devem ser chamados na EDT. */
public class PedidoApiClient {

    private static final Logger log = LoggerFactory.getLogger(PedidoApiClient.class);

    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private static final String RESPOSTA_INESPERADA =
            "O servidor respondeu de forma inesperada. Verifique o endereço configurado.";
    private static final String SEM_RESPOSTA =
            "Não foi possível obter resposta do servidor. Verifique se ele está no ar e tente novamente.";

    private final HttpUrl baseUrl;
    private final OkHttpClient http = new OkHttpClient.Builder()
            .connectTimeout(Duration.ofSeconds(3))
            .readTimeout(Duration.ofSeconds(10))
            .build();
    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    public PedidoApiClient(HttpUrl baseUrl) {
        this.baseUrl = baseUrl;
    }

    public void enviar(Pedido pedido) throws ApiException {
        Request requisicao = new Request.Builder()
                .url(url("api/pedidos"))
                .post(RequestBody.create(paraJson(pedido), JSON))
                .build();

        Resposta resposta = executar(requisicao);

        if (resposta.getStatus() == 202) {
            return;
        }
        String mensagem = lerMensagem(resposta);
        boolean recusado = resposta.getStatus() == 400 || resposta.getStatus() == 409;
        throw new ApiException(
                recusado ? ApiException.Tipo.PEDIDO_RECUSADO : ApiException.Tipo.ERRO_SERVIDOR, mensagem);
    }

    public SituacaoPedido consultarStatus(UUID id) throws ApiException {
        Request requisicao = new Request.Builder()
                .url(url("api/pedidos/status/" + id))
                .build();

        Resposta resposta = executar(requisicao);

        if (resposta.getStatus() == 200) {
            return lerSituacao(resposta);
        }
        String mensagem = lerMensagem(resposta);
        throw new ApiException(
                resposta.getStatus() == 404 ? ApiException.Tipo.NAO_ENCONTRADO : ApiException.Tipo.ERRO_SERVIDOR, mensagem);
    }

    private HttpUrl url(String caminho) {
        return baseUrl.newBuilder().addPathSegments(caminho).build();
    }

    private String paraJson(Pedido pedido) {
        try {
            return objectMapper.writeValueAsString(pedido);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Pedido não pôde ser convertido em JSON", e);
        }
    }

    private Resposta executar(Request requisicao) throws ApiException {
        try (Response resposta = http.newCall(requisicao).execute()) {
            log.debug("{} {}: {}", requisicao.method(), requisicao.url(), resposta.code());
            return new Resposta(resposta.code(), resposta.body().string());
        } catch (IOException e) {
            log.warn("{} {}: sem resposta ({})", requisicao.method(), requisicao.url(), e.toString());
            throw new ApiException(ApiException.Tipo.SERVIDOR_OFFLINE, SEM_RESPOSTA, e);
        }
    }

    private SituacaoPedido lerSituacao(Resposta resposta) throws ApiException {
        String status = lerCampo(resposta, "status");
        try {
            return SituacaoPedido.valueOf(status);
        } catch (IllegalArgumentException e) {
            throw respostaInesperada(resposta, e);
        }
    }

    private String lerMensagem(Resposta resposta) throws ApiException {
        return lerCampo(resposta, "mensagem");
    }

    private String lerCampo(Resposta resposta, String campo) throws ApiException {
        String valor;
        try {
            valor = objectMapper.readTree(resposta.getCorpo()).path(campo).asText();
        } catch (JsonProcessingException e) {
            throw respostaInesperada(resposta, e);
        }
        if (valor.isEmpty()) {
            throw respostaInesperada(resposta, null);
        }
        return valor;
    }

    private static ApiException respostaInesperada(Resposta resposta, Exception causa) {
        log.warn("Resposta fora do contrato, HTTP {}", resposta.getStatus());
        return new ApiException(ApiException.Tipo.ERRO_SERVIDOR, RESPOSTA_INESPERADA, causa);
    }
}
