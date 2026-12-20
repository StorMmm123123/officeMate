package officemate.reservation.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import officemate.global.security.AuthUser;
import officemate.reservation.dto.ReservationCreateRequest;
import officemate.reservation.dto.ReservationResponse;
import officemate.reservation.dto.ReservationUpdateRequest;
import officemate.reservation.service.ReservationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/**
 * 4번 회의실 영역: 회의실 예약 API (로그인 사용자)
 *
 * 요청한 사람은 JWT 필터가 넣어 준 로그인 사용자(AuthUser)로 정한다.
 * 헤더로 id 를 받지 않으므로 다른 사람인 척 예약·변경·취소할 수 없다.
 */
@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;

    // 예약 (사유 포함, 바로 확정) → 201 Created + Location
    @PostMapping
    public ResponseEntity<ReservationResponse> reserve(@AuthenticationPrincipal AuthUser user,
                                                       @Valid @RequestBody ReservationCreateRequest request) {
        ReservationResponse response = reservationService.reserve(user.id(), request);
        return ResponseEntity.created(URI.create("/api/reservations/" + response.id()))
                .body(response);
    }

    // 내 예약 목록
    @GetMapping("/me")
    public ResponseEntity<List<ReservationResponse>> getMyReservations(@AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.ok(reservationService.getMyReservations(user.id()));
    }

    // 내 예약 변경 → 200 OK (바꾼 예약)
    @PutMapping("/{id}")
    public ResponseEntity<ReservationResponse> update(@AuthenticationPrincipal AuthUser user,
                                                      @PathVariable Long id,
                                                      @Valid @RequestBody ReservationUpdateRequest request) {
        return ResponseEntity.ok(reservationService.update(user.id(), id, request));
    }

    // 내 예약 취소 → 204 No Content (기록은 CANCELED 상태로 남는다)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancel(@AuthenticationPrincipal AuthUser user,
                                       @PathVariable Long id) {
        reservationService.cancel(user.id(), id);
        return ResponseEntity.noContent().build();
    }
}
