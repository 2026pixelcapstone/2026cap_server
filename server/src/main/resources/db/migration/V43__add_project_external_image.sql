-- 외부 이미지(PNG 가져오기·스프라이트시트·붙여넣기)를 한 번이라도 넣은 프로젝트 표시.
-- 표시가 있으면 전용 갤러리(직접 그린 작품만)에 올릴 수 없다. 한 번 켜지면 끄지 않는다.
ALTER TABLE projects ADD COLUMN has_external_image BOOLEAN NOT NULL DEFAULT FALSE;
