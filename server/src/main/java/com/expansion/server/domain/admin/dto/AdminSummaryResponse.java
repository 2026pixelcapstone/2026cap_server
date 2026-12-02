package com.expansion.server.domain.admin.dto;

import java.math.BigDecimal;

/**
 * 관리자 대시보드 숫자(조회 시점 기준). '오늘'은 KST 0시부터.
 * paymentsToday·paymentAmountToday = 오늘 만들어진 결제 중 완료(SUCCESS·HELD·RELEASED)된 것.
 */
public record AdminSummaryResponse(
        long users,
        long usersToday,
        long posts,
        long postsToday,
        long assets,
        long activeCommissions,
        long paymentsToday,
        BigDecimal paymentAmountToday,
        long challengeTopicsUpcoming
) {}
