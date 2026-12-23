package com.app.globalgates.integration;

import com.app.globalgates.config.RabbitmqConfig;
import com.app.globalgates.dto.chat.ChatMessageDTO;
import com.app.globalgates.service.ProducerService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.AnonymousQueue;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;

// 저장이 확정된 메시지만 RabbitMQ 로 나가는지 실제 DB 와 실제 큐로 확인한다.
// IDE 에서 바로 실행하면 실제 DB 에 붙을 수 있어 verify.sh 가 넣는 값이 있을 때만 켜진다.
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "GG_TEST_ENV", matches = "local")
class ChatSendIntegrationTest {

    private static final long ARRIVE_TIMEOUT_MS = 5_000;
    private static final long ABSENT_TIMEOUT_MS = 1_000;

    @Autowired private ProducerService producerService;
    @Autowired private TransactionTemplate transactionTemplate;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private AmqpAdmin amqpAdmin;
    @Autowired private DirectExchange chatExchange;
    @MockitoSpyBean private RabbitTemplate rabbitTemplate;

    private Long roomId;
    private Long senderId;
    private Queue probe;

    @BeforeEach
    void setUp() {
        roomId = jdbcTemplate.queryForObject("select id from tbl_conversation where title = 'it-chat'", Long.class);
        senderId = jdbcTemplate.queryForObject("select id from tbl_member where member_handle = '@it-sender'", Long.class);
        probe = new AnonymousQueue();
        amqpAdmin.declareQueue(probe);
        amqpAdmin.declareBinding(BindingBuilder.bind(probe).to(chatExchange).with(RabbitmqConfig.CHAT_ROUTING_KEY));
    }

    @AfterEach
    void removeProbe() {
        amqpAdmin.deleteQueue(probe.getName());
    }

    @Test
    @DisplayName("커밋되면 DB에 남고 큐에 같은 메시지가 도착한다")
    void committed_isStoredAndArrives() {
        ChatMessageDTO saved = producerService.sendMessage(message("커밋되는 메시지"));

        ChatMessageDTO arrived = (ChatMessageDTO) rabbitTemplate.receiveAndConvert(probe.getName(), ARRIVE_TIMEOUT_MS);
        assertThat(countInDb("커밋되는 메시지")).isEqualTo(1);
        assertThat(arrived).isNotNull();
        assertThat(arrived.getId()).isEqualTo(saved.getId());
        assertThat(arrived.getConversationId()).isEqualTo(roomId);
        assertThat(arrived.getSenderId()).isEqualTo(senderId);
        assertThat(arrived.getContent()).isEqualTo("커밋되는 메시지");
    }

    @Test
    @DisplayName("발행하는 순간 이미 커밋되어 다른 트랜잭션에서도 보인다")
    void published_onlyAfterCommit() {
        TransactionTemplate otherTransaction = new TransactionTemplate(transactionTemplate.getTransactionManager());
        otherTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        AtomicInteger visibleAtPublish = new AtomicInteger(-1);
        doAnswer(invocation -> {
            visibleAtPublish.set(otherTransaction.execute(status -> countInDb("발행 시점 메시지")));
            return invocation.callRealMethod();
        }).when(rabbitTemplate)
                .convertAndSend(eq(RabbitmqConfig.CHAT_EXCHANGE), eq(RabbitmqConfig.CHAT_ROUTING_KEY), any(Object.class));

        producerService.sendMessage(message("발행 시점 메시지"));

        assertThat(visibleAtPublish).hasValue(1);
    }

    @Test
    @DisplayName("롤백되면 DB에 없고 큐에도 도착하지 않는다")
    void rolledBack_isNeitherStoredNorPublished() {
        transactionTemplate.executeWithoutResult(status -> {
            producerService.sendMessage(message("롤백되는 메시지"));
            status.setRollbackOnly();
        });

        assertThat(countInDb("롤백되는 메시지")).isZero();
        assertThat(rabbitTemplate.receive(probe.getName(), ABSENT_TIMEOUT_MS)).isNull();
    }

    private int countInDb(String content) {
        return jdbcTemplate.queryForObject("select count(*) from tbl_message where content = ?", Integer.class, content);
    }

    private ChatMessageDTO message(String content) {
        ChatMessageDTO dto = new ChatMessageDTO();
        dto.setConversationId(roomId);
        dto.setSenderId(senderId);
        dto.setSenderName("통합발신");
        dto.setContent(content);
        return dto;
    }
}
