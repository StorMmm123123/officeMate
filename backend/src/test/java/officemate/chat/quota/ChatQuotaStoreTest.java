package officemate.chat.quota;

import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.observation.ChatModelObservationContext;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.ai.embedding.EmbeddingResponseMetadata;
import org.springframework.ai.embedding.observation.EmbeddingModelObservationContext;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import officemate.global.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.*;

@DataJpaTest(properties = {
        "spring.test.database.replace=NONE",
        "spring.datasource.url=jdbc:h2:mem:quota;MODE=MariaDB;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "officemate.chat.quota.tokens=1500", "officemate.chat.quota.per-minute=2"
})
@Import({ChatQuotaStore.class, ChatUsage.MeterConfiguration.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class ChatQuotaStoreTest {
    @Autowired ChatQuotaStore store;
    @Autowired JdbcTemplate db;
    @Autowired ObservationRegistry registry;

    @Test
    void alignsDailyAndDemoRefillsWithKoreanTime() {
        long now = Instant.parse("2026-12-18T14:51:00Z").toEpochMilli();
        assertThat(ChatQuotaStore.nextReset(now, Duration.ofDays(1)))
                .isEqualTo(Instant.parse("2026-12-18T15:00:00Z").toEpochMilli());
        assertThat(ChatQuotaStore.nextReset(now, Duration.ofMinutes(5)))
                .isEqualTo(Instant.parse("2026-12-18T14:55:00Z").toEpochMilli());
    }

    @Test
    void addsEmbeddingAndChatRoundsWithoutDoubleChargingCumulativeUsage() {
        String key = "user:41";
        store.countQuestion(key);
        try (var usage = new ChatUsage(store, key)) {
            var embedding = EmbeddingModelObservationContext.builder().provider("openai")
                    .embeddingRequest(new EmbeddingRequest(List.of("질문"), null)).build();
            embedding.setResponse(new EmbeddingResponse(List.of(),
                    new EmbeddingResponseMetadata("test", new DefaultUsage(12, 0))));
            Observation.createNotStarted("embedding", () -> embedding, registry).start().stop();
            for (int tokens : new int[]{30, 50}) {
                var chat = ChatModelObservationContext.builder().provider("openai").prompt(new Prompt("질문")).build();
                chat.setResponse(response(tokens));
                Observation.createNotStarted("chat", () -> chat, registry).start().stop();
            }
            usage.record(response(80));
            usage.record(response(17)); // 별도 모델 호출도 합산한다.
        }
        assertThat(used(key)).isEqualTo(109);
    }

    private ChatResponse response(int tokens) {
        return new ChatResponse(List.of(), ChatResponseMetadata.builder().usage(new DefaultUsage(tokens, 0)).build());
    }

    private long used(String key) {
        return db.queryForObject("select used_tokens from chat_quota where employee_key=?", Long.class, key);
    }

    @Test
    void failedSearchReleasesReservationAndMissingUsageKeepsEstimate() {
        String key = "user:51";
        store.countQuestion(key);
        assertThatThrownBy(() -> {
            try (var ignored = new ChatUsage(store, key)) {
                throw new IllegalStateException("search failed");
            }
        }).isInstanceOf(IllegalStateException.class);
        assertThat(used(key)).isZero();
        try (var usage = new ChatUsage(store, key)) {
            usage.record(null);
        }
        assertThat(used(key)).isEqualTo(1000);
    }

    @Test
    void chargesActualUsageAndBlocksOnlyTheExhaustedUser() {
        String key = "user:11";
        store.countQuestion(key);
        var first = store.reserve(key);
        assertThat(first.reserved()).isEqualTo(1000);
        store.settle(first, 1300);
        var last = store.reserve(key);
        assertThat(last.reserved()).isEqualTo(200);
        store.settle(last, 220);
        assertThatThrownBy(() -> store.reserve(key)).isInstanceOf(BusinessException.class)
                .hasMessageContaining("00:00:00").hasMessageContaining("KST");
        store.countQuestion("user:12");
        assertThat(store.reserve("user:12").reserved()).isEqualTo(1000);
        db.update("update chat_quota set reset_at=1 where employee_key=?", key);
        assertThat(store.reserve(key).reserved()).isEqualTo(1000);
    }

    @Test
    void rollingMinuteExpiresOldQuestions() {
        String key = "user:21";
        store.countQuestion(key);
        store.countQuestion(key);
        assertThatThrownBy(() -> store.countQuestion(key)).isInstanceOf(BusinessException.class)
                .hasMessageContaining("1분");
        db.update("update chat_quota set request_times=? where employee_key=?",
                "1," + System.currentTimeMillis(), key);
        store.countQuestion(key);
    }

    @Test
    void onlyOneConcurrentReservationSucceedsAndLeaseCanRecover() throws Exception {
        String key = "user:31";
        store.countQuestion(key);
        var start = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(2);
        try {
            java.util.concurrent.Callable<ChatQuotaStore.Reservation> attempt = () -> {
                start.await();
                try {
                    return store.reserve(key);
                } catch (BusinessException ex) {
                    assertThat(ex.getErrorCode()).isEqualTo(ChatLimit.CHAT_IN_PROGRESS);
                    return null;
                }
            };
            var a = pool.submit(attempt);
            var b = pool.submit(attempt);
            start.countDown();
            var first = a.get(10, TimeUnit.SECONDS);
            var second = b.get(10, TimeUnit.SECONDS);
            assertThat(first == null ^ second == null).isTrue();
            db.update("update chat_quota set lease_until=1 where employee_key=?", key);
            var next = store.reserve(key);
            store.settle(first == null ? second : first, 50);
            assertThatThrownBy(() -> store.reserve(key)).isInstanceOf(BusinessException.class);
            store.settle(next, 40);
            assertThat(db.queryForObject("select used_tokens from chat_quota where employee_key=?", Long.class, key))
                    .isEqualTo(90);
        } finally {
            pool.shutdownNow();
        }
    }
}
