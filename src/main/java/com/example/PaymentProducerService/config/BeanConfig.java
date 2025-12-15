package com.example.PaymentProducerService.config;

import com.example.PaymentProducerService.dto.PaymentRequest;
import com.example.PaymentProducerService.entity.PaymentTransactionEntity;
import com.example.PaymentProducerService.events.PaymentRequestEvent;
import org.modelmapper.Converter;
import org.modelmapper.ModelMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;

@Configuration
public class BeanConfig {

    @Bean
    public ModelMapper modelMapper() {
        ModelMapper mapper = new ModelMapper();

        mapper.typeMap(PaymentRequest.class, PaymentTransactionEntity.class)
                .addMappings(m -> {
                    m.skip(PaymentTransactionEntity::setCreatedAt);
                    m.skip(PaymentTransactionEntity::setUpdatedAt);
                });

        // OffsetDateTime -> String converter
        Converter<OffsetDateTime, String> offsetDateTimeToString =
                ctx -> ctx.getSource() == null
                        ? null
                        : ctx.getSource()
                        .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);

        // Entity -> Event
        mapper.typeMap(PaymentTransactionEntity.class, PaymentRequestEvent.class)
                .addMappings(m -> {
                    m.using(offsetDateTimeToString)
                            .map(PaymentTransactionEntity::getCreatedAt,
                                    PaymentRequestEvent::setCreatedAt);
                    m.using(offsetDateTimeToString)
                            .map(PaymentTransactionEntity::getUpdatedAt,
                                    PaymentRequestEvent::setUpdatedAt);
                });
        return mapper;
    }

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
