package officemate.reservation.controller;

import lombok.RequiredArgsConstructor;
import officemate.global.security.AuthUser;
import officemate.reservation.dto.ReservationResponse;
import officemate.reservation.service.ReservationService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 4번 회의실 영역: 관리자 예약 관리 API
 *
 * /api/admin/** 는 SecurityConfig 에서 ADMIN 만 들어오게 막는다.
 * 주소 규칙이 바뀌어도 열리지 않도록 메서드에도 @PreAuthorize 를 붙이고,
 * Service 에서도 DB 의 역할을 한 번 더 확인한다.
 */
@RestController
@RequestMapping("/api/admin/reservations")
@RequiredArgsConstructor
public class AdminReservationController {

    private final ReservationService reservationService;

    // 전체 예약 목록. date 를 주면 그날만. 예) GET /api/admin/reservations?date=2026-12-18
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<List<ReservationResponse>> getAll(
            @AuthenticationPrincipal AuthUser admin,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(reservationService.getAllReservations(admin.id(), date));
    }

    // 예약 취소 → 204 No Content
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancel(@AuthenticationPrincipal AuthUser admin,
                                       @PathVariable Long id) {
        reservationService.cancelByAdmin(admin.id(), id);
        return ResponseEntity.noContent().build();
    }
}
