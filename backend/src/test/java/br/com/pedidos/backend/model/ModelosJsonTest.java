package br.com.pedidos.backend.model;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;

/** Os modelos não têm anotações; o formato JSON depende só do ObjectMapper da aplicação. */
@JsonTest
class ModelosJsonTest {

    private static final UUID ID = UUID.fromString("3f0c8f3e-5d0b-4a55-9a53-0f5b8a4f7c11");
    private static final LocalDateTime DATA = LocalDateTime.of(2026, 12, 26, 10, 30);

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void pedidoMantemOsDadosNaIdaENaVolta() throws Exception {
        String json = objectMapper.writeValueAsString(new Pedido(ID, "Teclado", 2, DATA));

        Pedido lido = objectMapper.readValue(json, Pedido.class);

        assertThat(lido.getId()).isEqualTo(ID);
        assertThat(lido.getProduto()).isEqualTo("Teclado");
        assertThat(lido.getQuantidade()).isEqualTo(2);
        assertThat(lido.getDataCriacao()).isEqualTo(DATA);
    }

    @Test
    void dataUsaFormatoIso() {
        JsonNode json = objectMapper.valueToTree(new Pedido(ID, "Teclado", 2, DATA));

        assertThat(json.get("dataCriacao").asText()).isEqualTo("2026-12-26T10:30:00");
    }

    @Test
    void statusDeSucessoNaoTemMensagemDeErro() {
        JsonNode json = objectMapper.valueToTree(StatusPedido.sucesso(ID, DATA));

        assertThat(json.fieldNames()).toIterable()
                .containsExactlyInAnyOrder("idPedido", "status", "dataProcessamento");
    }

    @Test
    void statusDeFalhaNaoTemDataDeProcessamento() {
        JsonNode json = objectMapper.valueToTree(StatusPedido.falha(ID, "falha simulada"));

        assertThat(json.fieldNames()).toIterable()
                .containsExactlyInAnyOrder("idPedido", "status", "mensagemErro");
    }
}
