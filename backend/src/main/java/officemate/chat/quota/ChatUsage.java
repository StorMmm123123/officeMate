package officemate.chat.quota;

import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationHandler;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.observation.ChatModelObservationContext;
import org.springframework.ai.embedding.observation.EmbeddingModelObservationContext;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// 동기식 /ask 처리 중 발생한 임베딩과 모델 호출만 집계한다. 문서 적재는 제외한다.
public final class ChatUsage implements AutoCloseable {
    private static final ThreadLocal<ChatUsage> CURRENT = new ThreadLocal<>();
    private final ChatQuotaStore store;
    private final ChatQuotaStore.Reservation reservation;
    private long embedding;
    private long chat;
    private long observedRounds;
    private boolean missing;

    public ChatUsage(ChatQuotaStore store, String key) {
        this.store = store;
        reservation = store.reserve(key);
        CURRENT.set(this);
    }

    public void record(ChatResponse response) {
        // ToolCallingAdvisor의 최종 usage는 여러 라운드의 합이다. 관측한 사용량과 중복 합산하지 않는다.
        int total = response == null ? 0 : response.getMetadata().getUsage().getTotalTokens();
        long callTokens = Math.max(observedRounds, total);
        if (callTokens == 0) missing = true;
        chat += callTokens;
        observedRounds = 0;
    }

    @Override
    public void close() {
        CURRENT.remove();
        long actual = embedding + chat + observedRounds;
        store.settle(reservation, missing ? Math.max(actual, reservation.reserved()) : actual);
    }

    @Configuration(proxyBeanMethods = false)
    static class MeterConfiguration {
        @Bean
        @ConditionalOnMissingBean(ObservationRegistry.class)
        ObservationRegistry chatObservationRegistry() {
            return ObservationRegistry.create();
        }

        @Bean
        org.springframework.beans.factory.SmartInitializingSingleton registerChatMeter(ObservationRegistry registry) {
            return () -> registry.observationConfig().observationHandler(new Meter());
        }
    }

    static class Meter implements ObservationHandler<Observation.Context> {
        @Override
        public boolean supportsContext(Observation.Context context) {
            return context instanceof EmbeddingModelObservationContext || context instanceof ChatModelObservationContext;
        }

        @Override
        public void onStop(Observation.Context context) {
            ChatUsage usage = CURRENT.get();
            if (usage == null) return;
            if (context instanceof EmbeddingModelObservationContext e && e.getResponse() != null) {
                usage.embedding += e.getResponse().getMetadata().getUsage().getTotalTokens();
            }
            if (context instanceof ChatModelObservationContext c && c.getResponse() != null) {
                usage.observedRounds += c.getResponse().getMetadata().getUsage().getTotalTokens();
            }
        }
    }
}
