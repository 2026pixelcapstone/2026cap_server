-- V42: 프로필 배너(작가가 직접 올리는 넓은 그림) — 프로필 페이지·마이페이지·작가 서비스 상세에서 같이 씀.
-- 업로드는 POST /api/users/me/banner-image(서버가 profiles/{userId}/banner/ 에 저장), 없으면 화면이 기본 배경을 씀.
ALTER TABLE profiles ADD COLUMN banner_url VARCHAR(500);
