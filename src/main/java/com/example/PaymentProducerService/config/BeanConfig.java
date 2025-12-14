package com.example.PaymentProducerService.config;

import com.example.PaymentProducerService.dto.PaymentRequest;
import com.example.PaymentProducerService.entity.PaymentTransactionEntity;
import org.modelmapper.ModelMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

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

        return mapper;
    }

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
