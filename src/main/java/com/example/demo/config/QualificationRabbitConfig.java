package com.example.demo.config;

import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class QualificationRabbitConfig {

    public static final String EXCHANGE = "qualifications.exchange";
    public static final String UPLOADED_QUEUE = "qualifications.uploaded";
    public static final String RESULT_QUEUE = "qualifications.result";
    public static final String DEAD_EXCHANGE = "qualifications.dlx";
    public static final String DEAD_QUEUE = "qualifications.failed";

    @Bean
    public Declarables qualificationDeclarations() {

        DirectExchange exchange = new DirectExchange(EXCHANGE, true, false);
        DirectExchange deadExchange = new DirectExchange(DEAD_EXCHANGE, true, false);

        Queue uploadedQueue = QueueBuilder.durable(UPLOADED_QUEUE)
                .deadLetterExchange(DEAD_EXCHANGE)
                .deadLetterRoutingKey(DEAD_QUEUE)
                .build();

        Queue resultQueue = QueueBuilder.durable(RESULT_QUEUE)
                .deadLetterExchange(DEAD_EXCHANGE)
                .deadLetterRoutingKey(DEAD_QUEUE)
                .build();

        Queue deadQueue = QueueBuilder.durable(DEAD_QUEUE).build();

        var uploadedBinding = BindingBuilder.bind(uploadedQueue).to(exchange).with(UPLOADED_QUEUE);
        var resultBinding = BindingBuilder.bind(resultQueue).to(exchange).with(RESULT_QUEUE);
        var deadBinding = BindingBuilder.bind(deadQueue).to(deadExchange).with(DEAD_QUEUE);

        return new Declarables(exchange, deadExchange, uploadedQueue, resultQueue, deadQueue, uploadedBinding, resultBinding, deadBinding);
    }

    @Bean
    public JacksonJsonMessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }
}