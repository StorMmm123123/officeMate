package officemate.chat.service;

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

    String answer(String question, Map<String, Object> context, LocalDate today) {
        if (!context.containsKey(LeaveTools.USER_ID)) return null;
        String text = question.replaceAll("\\s+", "");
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

    String leaveRestriction(LocalDate date) {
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
