package com.example.PaymentProducerService.impl;

import com.example.PaymentProducerService.dto.PaymentRequest;
import com.example.PaymentProducerService.entity.PaymentTransactionEntity;
import com.example.PaymentProducerService.repository.PaymentRepository;
import com.example.PaymentProducerService.service.PaymentService;
import com.example.RiskScoringService.error.NotRetryableException;
import com.example.RiskScoringService.error.RetryableException;
import com.example.RiskScoringService.events.PaymentConfirmedEvent;
import com.example.RiskScoringService.events.PaymentRequestEvent;
import com.example.RiskScoringService.events.Transaction;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
public class PaymentServiceImpl implements PaymentService {
    @Value("${spring.kafka.topic.payment-request}")
    private String paymentRequestTopic;
    @Value("${spring.kafka.topic.payment-confirmed}")
    private String paymentValidateTopic;
    @Value("${spring.kafka.topic.transactions}")
    private String transactionsTopic;
    private final ModelMapper modelMapper;
    private final PaymentRepository paymentRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public PaymentServiceImpl(ModelMapper modelMapper, PaymentRepository paymentRepository, KafkaTemplate<String, Object> kafkaTemplate, RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.modelMapper = modelMapper;
        this.paymentRepository = paymentRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    @Transactional("transactionManager")
    @Override
    public PaymentRequest processPayment(PaymentRequest request) throws JsonProcessingException {

        /* Check new or existing payment */
        if (ObjectUtils.isNotEmpty(request.getId())) {
            paymentRepository.findById(request.getId()).ifPresentOrElse(existingPayment -> {
                request.setCreatedAt(existingPayment.getCreatedAt());
                request.setUpdatedAt(OffsetDateTime.now());
            }, () -> {
                /* Allow Jpa to auto generate ID */
                request.setId(null);
            });
        }

        /* Save to DB */
        PaymentTransactionEntity payment = modelMapper.map(request, PaymentTransactionEntity.class);
        PaymentTransactionEntity saved = paymentRepository.save(payment);
        log.info("Payment transaction saved with id: [{}]", saved.getId());

        /* request topic */
        PaymentRequestEvent paymentRequestEvent = modelMapper.map(saved, PaymentRequestEvent.class);
        paymentRequestEvent.setStatus("RECEIVED");
        String paymentReqString = objectMapper.writeValueAsString(paymentRequestEvent);
        CompletableFuture<SendResult<String, Object>> send = kafkaTemplate.send(paymentRequestTopic, saved.getId().toString(), paymentReqString);
        send.whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to send payment request event to topic: [{}] with payment value: [{}], error: [{}]", paymentRequestTopic, paymentRequestEvent, ex.getMessage());
                    } else {
                        RecordMetadata metadata = result.getRecordMetadata();
                        log.info("Successfully sent payment request event to topic: [{}] on partition: [{}] offset: [{}] with payment value: [{}], ", paymentRequestTopic, metadata.partition(), metadata.offset(), paymentRequestEvent);
                    }
                }
        );

        /* REST call to risk-scoring service. Stop this service to trigger error */
        try {
            callRemoteService();
        } catch (ResourceAccessException ex) {
            log.error(ex.getMessage());
            /* This will enable Kafka to keep retrying */
            throw new RetryableException(ex);
        } catch (Exception ex) {
            log.error(ex.getMessage());
            throw new NotRetryableException(ex);
        }

        /* validate topic */
        PaymentConfirmedEvent paymentConfirmedEvent = modelMapper.map(saved, PaymentConfirmedEvent.class);
        paymentConfirmedEvent.setStatus("COMPLETED");
        String confirmed = objectMapper.writeValueAsString(paymentConfirmedEvent);
        CompletableFuture<SendResult<String, Object>> send1 = kafkaTemplate.send(paymentValidateTopic, saved.getId().toString(), confirmed);

        send1.whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to send payment confirmed event to topic: [{}] with payment value: [{}], error: [{}]", paymentValidateTopic, paymentConfirmedEvent, ex.getMessage());
                    } else {
                        RecordMetadata metadata = result.getRecordMetadata();
                        log.info("Successfully sent payment confirmed event to topic: [{}] on partition: [{}] offset: [{}] with payment value: [{}], ", paymentValidateTopic, metadata.partition(), metadata.offset(), paymentConfirmedEvent);
                    }
                }
        );

        return modelMapper.map(saved, PaymentRequest.class);
    }

    private void callRemoteService() throws Exception {
        String requestUrl = "http://localhost:8082/status-check/200";
        ResponseEntity<String> response = restTemplate.exchange(requestUrl, HttpMethod.GET, null, String.class);

        if (response.getStatusCode().value() == HttpStatus.SERVICE_UNAVAILABLE.value()) {
            throw new Exception("Destination Microservice not availble");
        }

        if (response.getStatusCode().value() == HttpStatus.OK.value()) {
            log.info("Received response from risk-scoring service:: [{}]", response.getBody());
        }
    }

    public void sendSampleEvent() {
        int eventId = (int) (Math.random() * 1000);
        PaymentRequestEvent paymentRequestEvent = PaymentRequestEvent.builder()
                .id(eventId)
                .accountNumber("_ACCOUNT-" + eventId)
                .amount(new BigDecimal("1234.56"))
                .status("SAMPLE_STATUS")
                .createdAt(OffsetDateTime.now().toString())
                .updatedAt(OffsetDateTime.now().toString())
                .build();
        kafkaTemplate.send(paymentRequestTopic, paymentRequestEvent.getId().toString(), paymentRequestEvent);
        log.info("Sample payment event sent to topic: [{}] with payment value: [{}]", paymentRequestTopic, paymentRequestEvent);
    }

    @Override
    public void sendTransaction() {

        kafkaTemplate.executeInTransaction(kt -> {
            for (int i = 0; i < 50; i++) {

                ThreadLocalRandom current = ThreadLocalRandom.current();
                int transactionId = current.nextInt();
                double amount = BigDecimal
                        .valueOf(9000 + current.nextDouble(2000))
                        .setScale(2, RoundingMode.HALF_UP)
                        .doubleValue();

                Transaction transaction = Transaction.builder()
                        .transactionId(Integer.toString(transactionId))
                        .userId("USER_" + i)
                        .amount(amount)
                        .timestamp(OffsetDateTime.now().toString())
                        .build();

                String txnJson;
                try {
                    txnJson = objectMapper.writeValueAsString(transaction);
                } catch (JsonProcessingException e) {
                    throw new RuntimeException(e);
                }

                kt.send(transactionsTopic, Integer.toString(transactionId), txnJson);
            }
            return null;
        });
    }
}
