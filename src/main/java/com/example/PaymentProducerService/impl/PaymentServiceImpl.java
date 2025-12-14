package com.example.PaymentProducerService.impl;

import com.example.PaymentProducerService.dto.PaymentRequest;
import com.example.PaymentProducerService.entity.PaymentTransactionEntity;
import com.example.PaymentProducerService.repository.PaymentRepository;
import com.example.PaymentProducerService.service.PaymentService;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentServiceImpl implements PaymentService {
    @Value("${spring.kafka.topic.payment-request}")
    private String paymentRequestTopic;
    private final ModelMapper modelMapper;
    private final PaymentRepository paymentRepository;
    private final KafkaTemplate<Integer, Object> kafkaTemplate;

    public PaymentServiceImpl(ModelMapper modelMapper, PaymentRepository paymentRepository, KafkaTemplate<Integer, Object> kafkaTemplate) {
        this.modelMapper = modelMapper;
        this.paymentRepository = paymentRepository;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Transactional("transactionManager")
    @Override
    public PaymentRequest processPayment(PaymentRequest request) {

        PaymentTransactionEntity payment = modelMapper.map(request, PaymentTransactionEntity.class);
        PaymentTransactionEntity saved = paymentRepository.save(payment);
        kafkaTemplate.send(paymentRequestTopic, saved.getId(), saved);
        return modelMapper.map(saved, PaymentRequest.class);
    }
}
