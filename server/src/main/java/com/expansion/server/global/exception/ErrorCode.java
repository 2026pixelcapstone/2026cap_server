package com.expansion.server.global.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // 공통
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "잘못된 입력값입니다."),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "인증이 필요합니다."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "접근 권한이 없습니다."),
    NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 리소스입니다."),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 오류가 발생했습니다."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 요청 방식입니다."),
    IP_BLOCKED(HttpStatus.FORBIDDEN, "비정상적인 접근으로 차단되었습니다."),   // AbuseIpFilter(IP 평판 차단)

    // 인증
    INVALID_TOKEN(HttpStatus.UNAUTHORIZED, "유효하지 않은 토큰입니다."),
    EXPIRED_TOKEN(HttpStatus.UNAUTHORIZED, "만료된 토큰입니다."),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "유효하지 않은 리프레시 토큰입니다."),

    // 이메일 인증
    INVALID_VERIFICATION_TOKEN(HttpStatus.BAD_REQUEST, "유효하지 않은 인증 링크입니다."),
    EXPIRED_VERIFICATION_TOKEN(HttpStatus.BAD_REQUEST, "만료된 인증 링크입니다. 인증 메일을 다시 요청해 주세요."),
    ALREADY_VERIFIED(HttpStatus.CONFLICT, "이미 인증된 이메일입니다."),
    EMAIL_NOT_VERIFIED(HttpStatus.FORBIDDEN, "이메일 인증 후 이용할 수 있습니다."),
    MAIL_SEND_FAILED(HttpStatus.BAD_GATEWAY, "메일 발송에 실패했습니다. 잠시 후 다시 시도해 주세요."),
    VERIFICATION_RESEND_COOLDOWN(HttpStatus.TOO_MANY_REQUESTS, "인증 메일은 1분에 한 번 다시 보낼 수 있습니다. 잠시 후 다시 시도해 주세요."),
    VERIFICATION_RESEND_LIMIT(HttpStatus.TOO_MANY_REQUESTS, "인증 메일은 24시간에 5번까지 보낼 수 있습니다. 나중에 다시 시도해 주세요."),

    // 사용자
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 사용자입니다."),
    EMAIL_ALREADY_EXISTS(HttpStatus.CONFLICT, "이미 사용 중인 이메일입니다."),
    NICKNAME_ALREADY_EXISTS(HttpStatus.CONFLICT, "이미 사용 중인 닉네임입니다."),
    RESERVED_NICKNAME(HttpStatus.BAD_REQUEST, "사용할 수 없는 닉네임입니다."),
    INVALID_PASSWORD(HttpStatus.BAD_REQUEST, "비밀번호가 올바르지 않습니다."),
    // 로그인 실패 — 없는 이메일/비밀번호 틀림/소셜 전용을 구분하지 않음(가입 여부 노출 방지). 401은 프론트 리프레시 흐름과 겹쳐 400
    LOGIN_FAILED(HttpStatus.BAD_REQUEST, "이메일 또는 비밀번호가 올바르지 않습니다."),
    SAME_PASSWORD(HttpStatus.BAD_REQUEST, "새 비밀번호가 현재 비밀번호와 같습니다."),
    PASSWORD_NOT_SET(HttpStatus.BAD_REQUEST, "소셜 로그인 계정은 비밀번호가 없습니다."),
    INVALID_RESET_TOKEN(HttpStatus.BAD_REQUEST, "유효하지 않거나 이미 사용된 재설정 링크입니다. 비밀번호 찾기를 다시 요청해 주세요."),
    EXPIRED_RESET_TOKEN(HttpStatus.BAD_REQUEST, "만료된 재설정 링크입니다. 비밀번호 찾기를 다시 요청해 주세요."),
    BANNED_USER(HttpStatus.FORBIDDEN, "정지된 계정입니다."),
    DELETED_USER(HttpStatus.GONE, "탈퇴한 계정입니다."),
    // 회원 탈퇴 — 본인 확인 실패는 401이 아니라 400(401이면 프론트가 토큰 갱신·로그아웃으로 처리함)
    WITHDRAWAL_PASSWORD_MISMATCH(HttpStatus.BAD_REQUEST, "비밀번호가 일치하지 않습니다."),
    WITHDRAWAL_CONFIRM_MISMATCH(HttpStatus.BAD_REQUEST, "확인용 닉네임이 일치하지 않습니다."),
    WITHDRAWAL_ACTIVE_COMMISSION(HttpStatus.CONFLICT, "진행 중인 거래가 있어 탈퇴할 수 없습니다. 거래를 완료하거나 취소한 뒤 다시 시도해 주세요."),
    CANNOT_FOLLOW_SELF(HttpStatus.BAD_REQUEST, "자기 자신을 팔로우할 수 없습니다."),
    ALREADY_FOLLOWING(HttpStatus.CONFLICT, "이미 팔로우한 사용자입니다."),

    // 공통 접근
    ACCESS_DENIED(HttpStatus.FORBIDDEN, "접근 권한이 없습니다."),

    // 갤러리
    POST_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 게시물입니다."),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "요청한 경로를 찾을 수 없습니다."),
    POST_ACCESS_DENIED(HttpStatus.FORBIDDEN, "해당 게시물에 접근 권한이 없습니다."),
    NOT_EDITABLE_POST(HttpStatus.FORBIDDEN, "리믹스가 허용되지 않은 게시물입니다."),
    COMMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 댓글입니다."),

    // 에셋
    ASSET_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 에셋입니다."),
    ALREADY_PURCHASED(HttpStatus.CONFLICT, "이미 구매한 에셋입니다."),
    PURCHASE_REQUIRED(HttpStatus.FORBIDDEN, "에셋 구매 후 이용 가능합니다."),
    ASSET_DISCONTINUED(HttpStatus.CONFLICT, "판매가 중지된 에셋입니다."),

    // 에디터
    PROJECT_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 프로젝트입니다."),
    PROJECT_ACCESS_DENIED(HttpStatus.FORBIDDEN, "해당 프로젝트에 접근 권한이 없습니다."),
    FRAME_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 프레임입니다."),
    // 커미션
    COMMISSION_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 커미션입니다."),
    ARTIST_SERVICE_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 작가 서비스입니다."),
    INVALID_COMMISSION_STATUS(HttpStatus.BAD_REQUEST, "유효하지 않은 커미션 상태 전환입니다."),
    APPLICATION_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 지원입니다."),
    ALREADY_APPLIED(HttpStatus.CONFLICT, "이미 지원한 의뢰입니다."),
    DELIVERY_REQUIRED(HttpStatus.BAD_REQUEST, "납품 파일을 먼저 업로드해야 검토를 요청할 수 있습니다."),
    PROPOSED_PRICE_BELOW_BUDGET(HttpStatus.BAD_REQUEST, "제안 금액은 의뢰자가 설정한 최소 예산 이상이어야 합니다."),
    COMMISSION_NOT_COMPLETED(HttpStatus.BAD_REQUEST, "완료된 거래에만 리뷰를 작성할 수 있습니다."),
    REVIEW_ALREADY_EXISTS(HttpStatus.CONFLICT, "이미 이 거래의 리뷰가 처리되었습니다. 새로고침 후 확인해주세요."),
    INVALID_PRICE_RANGE(HttpStatus.BAD_REQUEST, "최소 금액은 최대 금액보다 클 수 없습니다."),
    COMMISSION_SELF_ORDER(HttpStatus.BAD_REQUEST, "본인의 서비스에는 의뢰할 수 없습니다."),
    ARTIST_SERVICE_CLOSED(HttpStatus.CONFLICT, "마감된 서비스입니다."),
    SERVICE_PRICE_NOT_SET(HttpStatus.BAD_REQUEST, "가격이 정해지지 않은 서비스입니다."),
    COMMISSION_PRICE_OUT_OF_RANGE(HttpStatus.BAD_REQUEST, "의뢰 금액이 서비스 가격 범위를 벗어났습니다."),
    COMMISSION_ALREADY_ACTIVE(HttpStatus.CONFLICT, "이 서비스로 진행 중인 거래가 이미 있습니다."),

    // 파일 업로드
    FILE_UPLOAD_DISABLED(HttpStatus.SERVICE_UNAVAILABLE, "파일 업로드 기능이 비활성화되어 있습니다. (R2 미설정)"),
    FILE_TOO_LARGE(HttpStatus.PAYLOAD_TOO_LARGE, "업로드 가능한 파일 크기를 초과했습니다. (최대 10MB)"),
    PROFILE_IMAGE_TOO_LARGE(HttpStatus.PAYLOAD_TOO_LARGE, "프로필 이미지는 최대 2MB까지 업로드할 수 있습니다."),
    BANNER_IMAGE_TOO_LARGE(HttpStatus.PAYLOAD_TOO_LARGE, "배너 이미지는 최대 5MB까지 업로드할 수 있습니다."),
    INVALID_IMAGE_TYPE(HttpStatus.BAD_REQUEST, "PNG, JPEG, GIF, WebP 이미지만 업로드할 수 있습니다."),
    INVALID_UPLOAD_FOLDER(HttpStatus.BAD_REQUEST, "허용되지 않은 업로드 위치입니다."),
    FILE_TYPE_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "이 위치에 올릴 수 없는 파일 형식입니다."),

    // 팔레트
    PALETTE_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 팔레트입니다."),
    INVALID_PALETTE_COLORS(HttpStatus.BAD_REQUEST, "팔레트는 서로 다른 색 2~256개로 만들 수 있습니다."),

    // 주간 챌린지
    CHALLENGE_NOT_OPEN(HttpStatus.CONFLICT, "이번 주 챌린지가 아직 준비 중입니다."),
    CHALLENGE_ENTRY_NOT_FOUND(HttpStatus.NOT_FOUND, "이번 주 챌린지에 참가한 작품이 없습니다."),
    CHALLENGE_ENTRY_OUT_OF_PERIOD(HttpStatus.BAD_REQUEST, "이번 주 챌린지 기간에 올린 작품만 참가할 수 있습니다."),
    CHALLENGE_ENTRY_NOT_PUBLIC(HttpStatus.BAD_REQUEST, "공개 작품만 챌린지에 참가할 수 있습니다."),
    CHALLENGE_ENTRY_REMIX(HttpStatus.BAD_REQUEST, "리믹스 작품은 챌린지에 참가할 수 없습니다."),
    CHALLENGE_TOPIC_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 챌린지 주제입니다."),
    CHALLENGE_TOPIC_DUPLICATE(HttpStatus.CONFLICT, "이미 같은 챌린지 주제가 있습니다."),
    INVALID_CHALLENGE_TOPIC(HttpStatus.BAD_REQUEST, "주제는 2~10자, 설명은 100자 이하로 입력해 주세요."),

    // 공동 픽셀 캔버스(C-3) — 429는 Cloudflare 레이트리밋 429와 code로 구분
    CANVAS_COOLDOWN(HttpStatus.TOO_MANY_REQUESTS, "다음 칸은 잠시 후에 찍을 수 있습니다."),
    CANVAS_NOT_READY(HttpStatus.CONFLICT, "캔버스 시즌을 준비하고 있습니다. 잠시 후 다시 시도해 주세요."),

    // 알림
    NOTIFICATION_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 알림입니다."),

    // 에셋 평점
    RATING_NOT_ALLOWED(HttpStatus.FORBIDDEN, "평점은 해당 에셋을 구매(무료는 로그인)한 사용자만 남길 수 있으며, 작성자 본인은 평가할 수 없습니다."),

    // 에셋 구매/다운로드
    CANNOT_PURCHASE_FREE_ASSET(HttpStatus.BAD_REQUEST, "무료 에셋은 구매 대상이 아닙니다. 바로 다운로드할 수 있습니다."),
    DOWNLOAD_NOT_ALLOWED(HttpStatus.FORBIDDEN, "유료 에셋은 구매 후 다운로드할 수 있습니다."),

    // 카테고리/라이선스
    CATEGORY_NOT_FOUND(HttpStatus.BAD_REQUEST, "존재하지 않는 카테고리입니다."),
    LICENSE_TYPE_NOT_FOUND(HttpStatus.BAD_REQUEST, "존재하지 않는 라이선스 종류입니다."),

    // 결제
    PAYMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 결제입니다."),
    PAYMENT_NOT_REQUIRED(HttpStatus.BAD_REQUEST, "결제가 필요한 상태가 아닙니다."),
    PAYMENT_ALREADY_DONE(HttpStatus.CONFLICT, "이미 처리된 결제입니다."),
    PAYMENT_AMOUNT_MISMATCH(HttpStatus.BAD_REQUEST, "결제 금액이 일치하지 않습니다."),
    PAYMENT_CONFIRM_FAILED(HttpStatus.BAD_GATEWAY, "결제 승인에 실패했습니다. 잠시 후 다시 시도해 주세요."),
    PAYMENT_CANCEL_FAILED(HttpStatus.BAD_GATEWAY, "결제 취소에 실패했습니다. 잠시 후 다시 시도해 주세요."),

    // AI
    AI_SUGGEST_FAILED(HttpStatus.BAD_GATEWAY, "AI 추천에 실패했습니다. 잠시 후 다시 시도해 주세요."),
    // AI — 명암 제안(자체 모델, 내부 파이썬 서비스)
    SHADE_IMAGE_TOO_LARGE(HttpStatus.BAD_REQUEST, "명암 제안은 128×128 이하 그림만 할 수 있습니다."),
    SHADE_IMAGE_TOO_COMPLEX(HttpStatus.BAD_REQUEST, "색이 너무 많거나 잘게 흩어진 그림은 명암 제안을 할 수 없습니다. 평면 그림(기본색 + 외곽선)에서 써 주세요."),
    SHADE_IMAGE_TOO_SMALL(HttpStatus.BAD_REQUEST, "명암 제안은 불투명 칸이 100칸 이상인 그림만 할 수 있습니다."),
    SHADE_BODY_TOO_LARGE(HttpStatus.PAYLOAD_TOO_LARGE, "요청이 너무 큽니다."),
    SHADE_TOO_MANY_REQUESTS(HttpStatus.TOO_MANY_REQUESTS, "명암 제안은 5초에 한 번 요청할 수 있습니다. 잠시 후 다시 시도해 주세요."),
    SHADE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "명암 제안 서버에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요."),
    // AI — 중간 동작(가운데 프레임 생성, 작업 번호 방식)
    INBETWEEN_IMAGE_TOO_LARGE(HttpStatus.BAD_REQUEST, "중간 프레임 만들기는 긴 변 124칸 이하 캔버스만 할 수 있습니다."),
    INBETWEEN_SIZE_MISMATCH(HttpStatus.BAD_REQUEST, "두 프레임의 캔버스 크기가 같아야 합니다."),
    INBETWEEN_JOB_ACTIVE(HttpStatus.TOO_MANY_REQUESTS, "이미 만들고 있는 중간 프레임이 있습니다. 끝난 뒤 다시 눌러 주세요."),
    INBETWEEN_BUSY(HttpStatus.SERVICE_UNAVAILABLE, "중간 프레임을 만드는 사람이 많습니다. 잠시 후 다시 시도해 주세요."),
    INBETWEEN_JOB_NOT_FOUND(HttpStatus.NOT_FOUND, "만들던 작업을 찾을 수 없습니다. 다시 만들어 주세요."),
    INBETWEEN_FAILED(HttpStatus.BAD_GATEWAY, "중간 프레임을 만들지 못했습니다. 다시 시도해 주세요."),
    INBETWEEN_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "중간 동작 제안 서버에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요."),
    // AI — AI 명암 후보(명암 S1 생성 모델, 중간 동작과 같은 작업기·대기열)
    SHADE_GEN_IMAGE_TOO_LARGE(HttpStatus.BAD_REQUEST, "AI 명암 후보는 긴 변 124칸 이하 그림만 만들 수 있습니다."),
    SHADE_GEN_BAD_ANGLE(HttpStatus.BAD_REQUEST, "AI 명암 후보는 빛이 왼쪽 위·위·오른쪽 위일 때만 만들 수 있습니다."),
    SHADE_GEN_JOB_ACTIVE(HttpStatus.TOO_MANY_REQUESTS, "이미 만들고 있는 AI 명암 후보가 있습니다. 끝난 뒤 다시 눌러 주세요."),
    SHADE_GEN_BUSY(HttpStatus.SERVICE_UNAVAILABLE, "AI 생성을 기다리는 사람이 많습니다. 잠시 후 다시 시도해 주세요."),
    SHADE_GEN_FAILED(HttpStatus.BAD_GATEWAY, "AI 명암 후보를 만들지 못했습니다. 다시 시도해 주세요."),
    SHADE_GEN_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "AI 명암 후보 서버에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요.");

    private final HttpStatus status;
    private final String message;
}
