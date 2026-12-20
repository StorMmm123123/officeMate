package officemate.chat.service;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import officemate.chat.tool.LeaveTools;
import officemate.notice.dto.NoticeResponse;
import officemate.notice.tool.NoticeTools;
import officemate.reservation.entity.ReservationStatus;
import officemate.reservation.tool.MeetingRoomTools;
import org.springframework.ai.chat.model.ToolContext;

record DirectChatLookup(LeaveTools leave, NoticeTools notices, MeetingRoomTools rooms) {
    private static final String REQUEST = "(?:은|는|가|이|를|을)?(?:알려줘|알려주세요|보여줘|보여주세요|조회|확인|있어)?[?!.]*";
    private static final Pattern LEAVE = Pattern.compile(
            "(?:내|제|나의|저의)?(?:잔여연차|남은연차|연차잔여일수|연차(?:가|는)?(?:얼마|며칠|몇일)(?:나)?남았(?:어|나요|지)|(?:내|제)연차)" + REQUEST);
    private static final Pattern RESERVATIONS = Pattern.compile("(?:내|제|나의|저의)(?:회의실)?예약(?:내역|목록|현황)?" + REQUEST);
    private static final Pattern NOTICES = Pattern.compile("(오늘|내일)(?:의)?(?:회사|사내)?공지(?:사항)?" + REQUEST);
    private static final Pattern DAY = Pattern.compile(
            "오늘|내일|모레|어제|(?<!\\d)(?:(\\d{4})(?:년|[-./]))?(\\d{1,2})(?:월|[-./])(\\d{1,2})(?!\\d)일?");
    private static final Pattern LEAVE_TYPE = Pattern.compile("연차|휴가|반차");
    private static final Pattern RESTRICTION = Pattern.compile(
            "안[돼되됨될됐]|불가|제한|막[혀혔히힌]|못[쓰써내]|가능|쓸수있|낼수있|신청할수있|금지");
    private static final Pattern OTHER_TOPIC = Pattern.compile(
            "회의실|예약|이월|정산|승인|반려|취소|신청방법|신청절차|부터|까지|내년|작년|다음주|이번주");

    String answer(String question, Map<String, Object> context, LocalDate today) {
        if (!context.containsKey(LeaveTools.USER_ID)) return null;
        String text = question.replaceAll("\\s+", "");
        String restriction = leaveRestriction(text, today);
        if (restriction != null) return restriction;
        if (LEAVE.matcher(text).matches()) {
            return "잔여 연차는 " + leave.getMyRemainingLeave(new ToolContext(context)).stripTrailingZeros().toPlainString() + "일입니다.";
        }
        if (RESERVATIONS.matcher(text).matches()) {
            var reservations = rooms.getMyReservations();
            if (reservations.isEmpty()) return "회의실 예약 내역이 없습니다.";
            return reservations.stream().map(r -> "%s %s~%s %s (%s)".formatted(r.date(), r.startTime(),
                    r.endTime(), r.meetingRoomName(), r.status() == ReservationStatus.RESERVED ? "확정" : "취소"))
                    .collect(Collectors.joining("\n"));
        }
        var match = NOTICES.matcher(text);
        if (match.matches()) {
            var date = match.group(1).equals("오늘") ? today : today.plusDays(1);
            var items = notices.getNotices(date.toString());
            if (items.isEmpty()) return date + " 공지가 없습니다.";
            return date + " 공지\n" + items.stream().map(n -> n.title() + "\n" + n.content()
                    + (n.blockLeave() ? "\n휴가 신청 불가" : "")
                    + (n.blockReservation() ? "\n회의실 예약 불가" : "")).collect(Collectors.joining("\n\n"));
        }
        return null;
    }

    // 단일 날짜의 공지 제한만 판단한다. 기간·복합 질문은 첫 날짜만으로 결론 내리지 않는다.
    private String leaveRestriction(String text, LocalDate today) {
        if (!LEAVE_TYPE.matcher(text).find() || !RESTRICTION.matcher(text).find()
                || OTHER_TOPIC.matcher(text).find()) return null;
        var day = DAY.matcher(text);
        if (!day.find()) return null;
        LocalDate date;
        try {
            date = switch (day.group()) {
                case "오늘" -> today;
                case "내일" -> today.plusDays(1);
                case "모레" -> today.plusDays(2);
                case "어제" -> today.minusDays(1);
                default -> LocalDate.of(day.group(1) == null ? today.getYear() : Integer.parseInt(day.group(1)),
                        Integer.parseInt(day.group(2)), Integer.parseInt(day.group(3)));
            };
        } catch (DateTimeException invalid) {
            return "유효한 날짜를 입력해 주세요.";
        }
        if (day.find()) return null;
        var blocking = notices.getNotices(date.toString()).stream()
                .filter(NoticeResponse::blockLeave)
                .map(n -> "‘" + n.title() + "’")
                .distinct()
                .collect(Collectors.joining(", "));
        if (!blocking.isEmpty()) {
            return date + "에는 " + blocking + " 공지에 따라 휴가 신청이 제한됩니다.";
        }
        return date + "에는 휴가 신청을 제한하는 공지가 없습니다. "
                + "신청이 되지 않는다면 잔여 연차와 기존 휴가 신청 내역을 확인해 주세요.";
    }
}
