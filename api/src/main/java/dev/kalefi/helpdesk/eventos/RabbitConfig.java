package dev.kalefi.helpdesk.eventos;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class RabbitConfig {

    public static final String EXCHANGE = "helpdesk";
    /** Declarada aqui também para não perder eventos publicados antes do worker subir. */
    public static final String FILA_NOTIFICACOES = "notificacoes";

    @Bean
    TopicExchange helpdeskExchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    Queue filaNotificacoes() {
        return QueueBuilder.durable(FILA_NOTIFICACOES).build();
    }

    @Bean
    Binding notificacoesBinding(Queue filaNotificacoes, TopicExchange helpdeskExchange) {
        return BindingBuilder.bind(filaNotificacoes).to(helpdeskExchange).with("chamado.#");
    }

    @Bean
    JacksonJsonMessageConverter conversorJson() {
        return new JacksonJsonMessageConverter();
    }
}
