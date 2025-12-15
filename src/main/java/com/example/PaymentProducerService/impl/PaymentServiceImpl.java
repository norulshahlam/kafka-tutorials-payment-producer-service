package com.example.PaymentProducerService.impl;

import com.example.PaymentProducerService.dto.PaymentRequest;
import com.example.PaymentProducerService.entity.PaymentTransactionEntity;
import com.example.PaymentProducerService.events.PaymentEvent;
import com.example.PaymentProducerService.repository.PaymentRepository;
import com.example.PaymentProducerService.service.PaymentService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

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
    private final RestTemplate restTemplate;

    public PaymentServiceImpl(ModelMapper modelMapper, PaymentRepository paymentRepository, KafkaTemplate<Integer, Object> kafkaTemplate, RestTemplate restTemplate) {
        this.modelMapper = modelMapper;
        this.paymentRepository = paymentRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.restTemplate = restTemplate;
    }

    @Transactional("transactionManager")
    @Override
    public PaymentRequest processPayment(PaymentRequest request) {

        if (ObjectUtils.isNotEmpty(request.getId())) {
            paymentRepository.findById(request.getId()).ifPresent(existingPayment -> {
                request.setCreatedAt(existingPayment.getCreatedAt());
                request.setUpdatedAt(OffsetDateTime.now());
            });
        }

        PaymentTransactionEntity payment = modelMapper.map(request, PaymentTransactionEntity.class);
            PaymentTransactionEntity saved = paymentRepository.save(payment);
            log.info("Payment transaction saved with id: [{}]", saved.getId());
            PaymentEvent paymentEvent = modelMapper.map(saved, PaymentEvent.class);
            kafkaTemplate.send(paymentRequestTopic, saved.getId(), paymentEvent);
            log.info("Payment event sent to topic: [{}] with payment value: [{}]", paymentRequestTopic, paymentEvent);
            return modelMapper.map(saved, PaymentRequest.class);
        }

        private void callRemoteServce () throws Exception {
            String requestUrl = "http://localhost:8082/status-check/200";
            ResponseEntity<String> response = restTemplate.exchange(requestUrl, HttpMethod.GET, null, String.class);

            if (response.getStatusCode().value() == HttpStatus.SERVICE_UNAVAILABLE.value()) {
                throw new Exception("Destination Microservice not availble");
            }

            if (response.getStatusCode().value() == HttpStatus.OK.value()) {
                log.info("Received response from mock service: [{}]", response.getBody());
            }
        }

        public void sendSampleEvent () {
            int eventId = (int) (Math.random() * 1000);
            PaymentEvent paymentEvent = PaymentEvent.builder()
                    .id(eventId)
                    .accountNumber("_ACCOUNT-" + eventId)
                    .amount(new BigDecimal("1234.56"))
                    .status("SAMPLE_STATUS")
                    .createdAt(OffsetDateTime.now().toString())
                    .updatedAt(OffsetDateTime.now().toString())
                    .build();
            kafkaTemplate.send(paymentRequestTopic, paymentEvent.getId(), paymentEvent);
            log.info("Sample payment event sent to topic: [{}] with payment value: [{}]", paymentRequestTopic, paymentEvent);
        }

    }
