package com.example.PaymentProducerService.impl;

import com.example.PaymentProducerService.dto.PaymentRequest;
import com.example.PaymentProducerService.entity.PaymentTransactionEntity;
import com.example.PaymentProducerService.events.PaymentEvent;
import com.example.PaymentProducerService.repository.PaymentRepository;
import com.example.PaymentProducerService.service.PaymentService;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Slf4j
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
        log.info("Payment transaction saved with id: [{}]", saved.getId());
        PaymentEvent paymentEvent = modelMapper.map(saved, PaymentEvent.class);
        kafkaTemplate.send(paymentRequestTopic, saved.getId(), paymentEvent);
        log.info("Payment event sent to topic: [{}] with payment value: [{}]", paymentRequestTopic, paymentEvent);
        return modelMapper.map(saved, PaymentRequest.class);
    }

    public void sendSampleEvent() {
        int eventId = (int) (Math.random() * 1000);
        PaymentEvent paymentEvent = PaymentEvent.builder()
                .id(eventId)
                .accountNumber("_ACCOUNT-" + eventId)
                .amount(new BigDecimal("1234.56"))
                .status("SAMPLE_STATUS")
                .createdAt(OffsetDateTime.now())
                .updatedAt(OffsetDateTime.now())
                .build();
        kafkaTemplate.send(paymentRequestTopic, paymentEvent.getId(), paymentEvent);
        log.info("Sample payment event sent to topic: [{}] with payment value: [{}]", paymentRequestTopic, paymentEvent);
    }
}
