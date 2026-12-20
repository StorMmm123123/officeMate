package officemate.chat.service;

import tools.jackson.databind.json.JsonMapper;
import tools.jackson.core.JacksonException;
import java.util.List;
import java.util.regex.Pattern;
import officemate.regulation.dto.RegulationSearchResponse;

final class RegulationEvidence {
    static final String UNKNOWN = "제공된 사내 규정에서 확인할 수 없습니다.";
    private static final Pattern HEADING = Pattern.compile("(?m)^제\\d+조[ \\t]*\\([^\\r\\n)]+\\)");
    static final String SCHEMA = """
            {"type":"object","additionalProperties":false,"required":["kind","ids","answer"],
             "properties":{"kind":{"type":"string","enum":["rule","chat","unknown","approval","write","draft"]},
             "ids":{"type":"array","items":{"type":"integer"}},"answer":{"type":"string"}}}
            """;
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private record Result(String kind, List<Integer> ids, String answer) {}
    private int sourceCount;
    private final StringBuilder context = new StringBuilder();

    record Answer(String text, boolean cited) {}

    static Answer draft(String body) {
        if (body == null || body.isBlank()) return new Answer("공지 초안을 작성하지 못했습니다. 다시 요청해 주세요.", false);
        return new Answer("[공지 초안 · 미게시]\n" + body.strip(), false);
    }

    RegulationEvidence(List<RegulationSearchResponse> passages) {
        for (var hit : passages) {
            var matcher = HEADING.matcher(hit.content());
            int start = 0;
            String label = hit.fileName();
            while (matcher.find()) {
                add(label, hit.content().substring(start, matcher.start()));
                label = hit.fileName() + " " + matcher.group();
                start = matcher.end();
            }
            add(label, hit.content().substring(start));
        }
    }

    private void add(String label, String body) {
        if (body.isBlank()) return;
        sourceCount++;
        context.append("[R:").append(sourceCount).append("] [").append(label)
                .append("]\n").append(body.strip()).append("\n\n");
    }

    String context() {
        return context.isEmpty() ? "검색 결과 없음" : context.toString().strip();
    }

    Answer resolve(String raw, boolean policy) {
        var unknown = new Answer(UNKNOWN, false);
        if (raw == null) return unknown;
        Result result;
        try {
            result = JSON.readValue(raw, Result.class);
        } catch (JacksonException invalid) {
            return unknown;
        }
        if (result == null || result.ids() == null || result.answer() == null) return unknown;
        if ("approval".equals(result.kind())) return new Answer(ChatIntent.APPROVAL.reply, false);
        if ("write".equals(result.kind())) return new Answer(ChatIntent.WRITE.reply, false);
        if ("draft".equals(result.kind())) return draft(result.answer());
        String body = result.answer().strip();
        if (body.isEmpty() || body.contains("근거:") || body.contains(".txt") || body.contains("[R:")) return unknown;
        if (!policy && "chat".equals(result.kind()) && result.ids().isEmpty()) return new Answer(body, false);
        if (!"rule".equals(result.kind()) || result.ids().isEmpty() || body.equals(UNKNOWN)) return unknown;
        // 근거 번호는 내부 검증과 캐시 여부 판단에만 사용한다.
        for (Integer id : result.ids()) {
            if (id == null || id < 1 || id > sourceCount) return unknown;
        }
        return new Answer(body, true);
    }
}
