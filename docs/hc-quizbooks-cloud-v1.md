# Happy Children 문제책 클라우드 스키마 (2026-12-05)

이 변경은 **기존 운영 데이터, 대시보드, 앱 코드를 변경하지 않는 추가형 DB 마이그레이션**입니다.

## 추가 내용

- `public.quiz_books`: 가족별 문제책 제목/과목/학년
- `public.quiz_book_chapters`: 책 아래 단원
- `public.quiz_book_items`: 단원별 문제 JSON, 사진 경로, 부모 확인 여부
- `public.quiz_questions.image_path`: 기존 문제은행에 선택적으로 추가한 사진 경로
- 비공개 Storage 버킷 `hc-quiz-images` (이미지 5MB 제한; JPEG/PNG/WebP)

책·단원·문제 정답이 담긴 DB 행은 **가족 소유자만** 읽고 수정할 수 있습니다. 사진은 인증된 가족 구성원만 읽을 수 있고, 가족 소유자만 업로드/수정/삭제할 수 있습니다. 버킷은 공개하지 않습니다. 파일 경로는 `<family_uuid>/<book_uuid>/images/<filename>.webp` 구조를 사용합니다. 공개 `service_role` 키를 쓰지 마세요.

## 앱 연동 시 계약

1. 부모 로그인 JWT로 `quiz_books` → `quiz_book_chapters` → `quiz_book_items` 순서로 저장합니다. 각 단계의 `family_id`는 같아야 합니다.
2. HTML 제작기 JSON/ZIP 파일은 부모 앱에서 **검토 후** 업로드합니다. AI는 외부에서만 사용합니다.
3. 사진은 비공개 Storage에 업로드한 뒤, 반환된 **경로 문자열만** `image_path`에 기록합니다. 기존 Base64 사진을 DB나 정책 명령에 실어 전송하지 않도록 별도 앱 패치가 필요합니다.
4. 부모가 문제를 출제할 때 기존 `quiz_questions` / `quiz_assignments` 전송 흐름을 유지하고, 필요하면 `image_path`를 함께 전송합니다. 자녀 앱은 인증된 Storage 다운로드를 통해 사진을 표시하도록 별도 구현해야 합니다.
5. 문제책 데이터와 사진의 저장/재설치 복구, 중복 방지, 앱 오프라인 재동기화는 **V1.3.7 앱 ZIP에서 아직 구현·검증되지 않았습니다**. DB 준비만으로 앱 동기화가 자동으로 생기지 않습니다.
6. 기존 로컬 책장 JSON은 백업 후 마이그레이션하고, 삭제 없이 확인 후 전환해야 합니다.

## 운영 주의

GitHub Pages의 `/parent` 화면은 이 커밋에서 변경하지 않습니다. 기존 디자인·버튼을 보존하기 위해 별도로 앱 연동과 부모 웹을 점검해야 합니다. Supabase Auth/RLS 검증 및 실기 테스트 전에는 배포 완료로 표시하지 마세요.
