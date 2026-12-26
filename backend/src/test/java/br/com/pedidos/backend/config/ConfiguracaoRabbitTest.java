package br.com.pedidos.backend.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.amqp.RabbitProperties;
import org.springframework.boot.test.context.SpringBootTest;

/** Confere a configuração real da aplicação, sem iniciar o consumidor nem conectar ao broker. */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = "spring.rabbitmq.listener.simple.auto-startup=false")
class ConfiguracaoRabbitTest {

    @Autowired
    private List<Queue> filas;

    @Autowired
    private CachingConnectionFactory conexao;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private RabbitProperties propriedades;

    @Test
    void declaraAsQuatroFilas() {
        assertThat(filas.stream().map(Queue::getName).collect(Collectors.toList())).containsExactlyInAnyOrder(
                "pedidos.entrada.marcelo-segundo",
                "pedidos.entrada.marcelo-segundo.dlq",
                "pedidos.status.sucesso.marcelo-segundo",
                "pedidos.status.falha.marcelo-segundo");
        assertThat(filas).allMatch(Queue::isDurable);
    }

    /** Sem isto, a espera do PedidoPublisher pela confirmação sempre terminaria em timeout. */
    @Test
    void brokerConfirmaPublicacoesEDevolveMensagensSemFila() {
        assertThat(conexao.isPublisherConfirms()).isTrue();
        assertThat(conexao.isPublisherReturns()).isTrue();
        assertThat(rabbitTemplate.isMandatoryFor(new Message(new byte[0]))).isTrue();
    }

    @Test
    void mensagemRejeitadaNaoVoltaParaAFila() {
        assertThat(propriedades.getListener().getSimple().getDefaultRequeueRejected()).isFalse();
    }
}
