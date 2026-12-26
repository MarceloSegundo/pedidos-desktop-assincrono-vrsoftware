package br.com.pedidos.backend.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    private static final String EXCHANGE_PADRAO = "";

    /** Mensagens rejeitadas sem reenfileiramento são encaminhadas pelo broker para a DLQ. */
    @Bean
    public Queue filaEntrada(FilasProperties filas) {
        return QueueBuilder.durable(filas.entrada())
                .deadLetterExchange(EXCHANGE_PADRAO)
                .deadLetterRoutingKey(filas.dlq())
                .build();
    }

    @Bean
    public Queue filaDlq(FilasProperties filas) {
        return QueueBuilder.durable(filas.dlq()).build();
    }

    @Bean
    public Queue filaStatusSucesso(FilasProperties filas) {
        return QueueBuilder.durable(filas.statusSucesso()).build();
    }

    @Bean
    public Queue filaStatusFalha(FilasProperties filas) {
        return QueueBuilder.durable(filas.statusFalha()).build();
    }

    @Bean
    public MessageConverter messageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
