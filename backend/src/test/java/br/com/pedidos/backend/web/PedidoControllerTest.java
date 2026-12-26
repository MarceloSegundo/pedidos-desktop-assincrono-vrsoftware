package br.com.pedidos.backend.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.pedidos.backend.exception.PedidoDuplicadoException;
import br.com.pedidos.backend.exception.PedidoNaoEncontradoException;
import br.com.pedidos.backend.exception.PublicacaoException;
import br.com.pedidos.backend.model.Pedido;
import br.com.pedidos.backend.model.SituacaoPedido;
import br.com.pedidos.backend.service.PedidoService;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(PedidoController.class)
@ExtendWith(OutputCaptureExtension.class)
class PedidoControllerTest {

    private static final UUID ID = UUID.fromString("3f0c8f3e-5d0b-4a55-9a53-0f5b8a4f7c11");
    private static final String PEDIDO_VALIDO = json("\"Teclado\"", "2");

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PedidoService service;

    @Test
    void aceitaPedidoValido() throws Exception {
        enviar(PEDIDO_VALIDO)
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.id").value(ID.toString()));

        ArgumentCaptor<Pedido> recebido = ArgumentCaptor.forClass(Pedido.class);
        verify(service).receber(recebido.capture());
        assertThat(recebido.getValue().getId()).isEqualTo(ID);
        assertThat(recebido.getValue().getProduto()).isEqualTo("Teclado");
        assertThat(recebido.getValue().getQuantidade()).isEqualTo(2);
        assertThat(recebido.getValue().getDataCriacao()).isEqualTo(LocalDateTime.of(2026, 12, 26, 10, 30));
    }

    @Test
    void rejeitaProdutoVazio() throws Exception {
        verificarErro(enviar(json("\"  \"", "2")), 400, "produto não pode ser vazio");
        verifyNoInteractions(service);
    }

    @Test
    void rejeitaQuantidadeZero() throws Exception {
        verificarErro(enviar(json("\"Teclado\"", "0")), 400, "quantidade deve ser maior que zero");
        verifyNoInteractions(service);
    }

    @Test
    void rejeitaCamposAusentes() throws Exception {
        verificarErro(enviar("{}"), 400, "dataCriacao é obrigatória; id é obrigatório; "
                + "produto não pode ser vazio; quantidade deve ser maior que zero");
        verifyNoInteractions(service);
    }

    @Test
    void rejeitaQuantidadeDecimal() throws Exception {
        verificarErro(enviar(json("\"Teclado\"", "1.5")), 400, "JSON inválido");
        verifyNoInteractions(service);
    }

    @Test
    void rejeitaJsonMalformado() throws Exception {
        verificarErro(enviar("{"), 400, "JSON inválido");
        verifyNoInteractions(service);
    }

    @Test
    void informaIdRepetido() throws Exception {
        willThrow(new PedidoDuplicadoException(ID)).given(service).receber(any(Pedido.class));

        verificarErro(enviar(PEDIDO_VALIDO), 409, "Já existe um pedido com o id " + ID);
    }

    @Test
    void informaBrokerIndisponivel() throws Exception {
        willThrow(new PublicacaoException("detalhe interno", null)).given(service).receber(any(Pedido.class));

        verificarErro(enviar(PEDIDO_VALIDO), 503,
                "Serviço de mensageria indisponível. Tente novamente em instantes.");
    }

    @Test
    void escondeDetalhesDeErroInesperado() throws Exception {
        willThrow(new IllegalStateException("detalhe interno")).given(service).receber(any(Pedido.class));

        verificarErro(enviar(PEDIDO_VALIDO), 500, "Erro interno");
    }

    @Test
    void consultaStatus() throws Exception {
        given(service.consultar(ID)).willReturn(SituacaoPedido.PROCESSANDO);

        mockMvc.perform(get("/api/pedidos/status/{id}", ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ID.toString()))
                .andExpect(jsonPath("$.status").value("PROCESSANDO"));
    }

    @Test
    void consultaIdInvalido() throws Exception {
        verificarErro(mockMvc.perform(get("/api/pedidos/status/abc")), 400, "Valor inválido para id");
    }

    @Test
    void consultaIdDesconhecido() throws Exception {
        given(service.consultar(ID)).willThrow(new PedidoNaoEncontradoException(ID));

        verificarErro(mockMvc.perform(get("/api/pedidos/status/{id}", ID)), 404,
                "Pedido " + ID + " não encontrado");
    }

    @Test
    void errosDoProprioSpringUsamOMesmoFormato() throws Exception {
        verificarErro(mockMvc.perform(delete("/api/pedidos")), 405, "Method Not Allowed");
    }

    @Test
    void registraRequisicoesNoLog(CapturedOutput log) throws Exception {
        given(service.consultar(ID)).willReturn(SituacaoPedido.PROCESSANDO);

        enviar(PEDIDO_VALIDO);
        mockMvc.perform(get("/api/pedidos/status/{id}", ID));

        assertThat(log).contains("POST /api/pedidos: id=" + ID
                + ", produto=Teclado, quantidade=2, dataCriacao=2026-12-26T10:30");
        assertThat(log).contains("GET /api/pedidos/status/" + ID + ": PROCESSANDO");
    }

    @Test
    void registraRequisicaoInvalidaNoLog(CapturedOutput log) throws Exception {
        enviar(json("\"Teclado\"", "0"));

        assertThat(log).contains("quantidade deve ser maior que zero");
    }

    /** Sem isso, um cliente poderia forjar linhas de log pelo nome do produto. */
    @Test
    void produtoNaoQuebraLinhaDoLog(CapturedOutput log) throws Exception {
        enviar(json("\"Teclado\\nlinha forjada\"", "2"));

        assertThat(log).contains("produto=Teclado_linha forjada");
    }

    @Test
    void idInvalidoNaoQuebraLinhaDoLog(CapturedOutput log) throws Exception {
        enviar(PEDIDO_VALIDO.replace(ID.toString(), "abc\\nlinha forjada"))
                .andExpect(status().isBadRequest());

        assertThat(log).contains("linha forjada").doesNotContain("\nlinha forjada");
    }

    private ResultActions enviar(String corpo) throws Exception {
        return mockMvc.perform(post("/api/pedidos").contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    private static void verificarErro(ResultActions resposta, int status, String mensagem) throws Exception {
        resposta.andExpect(status().is(status))
                .andExpect(jsonPath("$.status").value(status))
                .andExpect(jsonPath("$.mensagem").value(mensagem));
    }

    private static String json(String produto, String quantidade) {
        return "{\"id\":\"" + ID + "\",\"produto\":" + produto + ",\"quantidade\":" + quantidade
                + ",\"dataCriacao\":\"2026-12-26T10:30:00\"}";
    }
}
