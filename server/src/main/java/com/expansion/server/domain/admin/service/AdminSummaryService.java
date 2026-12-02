package com.expansion.server.domain.admin.service;

import com.expansion.server.domain.admin.dto.AdminSummaryResponse;
import com.expansion.server.domain.commission.service.CommissionService;
import com.expansion.server.domain.payment.entity.PaymentStatus;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

/**
 * 관리자 대시보드 숫자 — 세기만 하는 쿼리 몇 개(테이블 변경 없음).
 * 권한은 SecurityConfig의 /api/admin/** → hasRole("ADMIN").
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminSummaryService {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final List<PaymentStatus> PAID = List.of(PaymentStatus.SUCCESS, PaymentStatus.HELD, PaymentStatus.RELEASED);

    private final EntityManager em;

    public AdminSummaryResponse summary() {
        // 오늘 = KST 0시. 저장 컬럼(LocalDateTime)은 서버 시간대라 같은 순간의 서버 시각으로 바꿔 비교(ChallengeWeek와 같은 방식)
        LocalDateTime today = ZonedDateTime.now(KST).toLocalDate().atStartOfDay(KST)
                .withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();

        long users = count("select count(u) from User u where u.status = 'ACTIVE'", null);
        long usersToday = count("select count(u) from User u where u.createdAt >= :t", today);
        long posts = count("select count(p) from GalleryPost p where p.deletedAt is null", null);
        long postsToday = count("select count(p) from GalleryPost p where p.deletedAt is null and p.createdAt >= :t", today);
        long assets = count("select count(a) from Asset a where a.status = 'ACTIVE'", null);
        long activeCommissions = em.createQuery("select count(c) from Commission c where c.status in :s", Long.class)
                .setParameter("s", CommissionService.ACTIVE_STATUSES).getSingleResult();
        Object[] pay = em.createQuery(
                        "select count(p), coalesce(sum(p.amount), 0) from Payment p where p.status in :s and p.createdAt >= :t", Object[].class)
                .setParameter("s", PAID).setParameter("t", today).getSingleResult();
        long upcoming = count("select count(t) from ChallengeTopic t where t.usedAt is null and t.status = 'ACTIVE'", null);

        return new AdminSummaryResponse(users, usersToday, posts, postsToday, assets, activeCommissions,
                ((Number) pay[0]).longValue(), toBigDecimal(pay[1]), upcoming);
    }

    private long count(String jpql, LocalDateTime t) {
        var q = em.createQuery(jpql, Long.class);
        if (t != null) q.setParameter("t", t);
        return q.getSingleResult();
    }

    private static BigDecimal toBigDecimal(Object v) {
        return v instanceof BigDecimal b ? b : new BigDecimal(String.valueOf(v));
    }
}
