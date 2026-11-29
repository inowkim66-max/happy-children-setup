# Happy Children 부모 웹 v1.0 (초기 연동본)
기준: Happy Children Android v1.1.13. Android ZIP 변경 없음. 원본 parent-web/index.html은 original-preview.html에 바이트 그대로 보존.

## 설정
1. 기존 Supabase 프로젝트 HTTPS URL 및 anon/publishable 공개 키를 config.js에 설정. service_role/secret 키 금지.
2. 기존 Supabase Auth 이메일/비밀번호 계정 및 RLS 정책 확인. 기존 schema/policies 001~008과 실제 서버 상태를 대조하고 누락이 있더라도 임의 실행하지 말 것.
3. GitHub 저장소에 이 폴더의 파일을 올리고 Pages 또는 HTTPS 정적 호스팅 배포. 비밀번호나 액세스 토큰을 저장소에 올리지 말 것.
4. 기존 Android 앱에서 보호자가 동일 Supabase 프로젝트의 부모 인증 후 가족/기기 등록과 동기화를 완료. 웹에서 로그인 및 아이 선택.

## 범위
- 실제 Auth REST 로그인, RLS 기반 child_devices 조회, 기기별 사용시간/앱 목록/앱 제한/알림/학습/보상 읽기 구현. 비밀번호/토큰 영구 저장 없음. 목록은 기기 단위이며 각 조회 최대 100건, 전체 합산 통계 아님.
- 기존 HTML은 시연이며 전체 Android Compose 디자인과 기능을 그대로 제공하는 실제 웹은 아님. GPS/캡처/음성/제어/학습 출제 등 미연동.
- 6자리 5분 일회용 등록 미구현: 별도 기기 인증, 서버 측 코드 해시·만료·1회 사용·시도 제한·가족 소유자 확인, Android 입력 UI 및 동기화 권한 변경 필요. 기존 부모 토큰을 아이 기기에서 분리하고 최소 권한 적용 필요.
- 로그인 실패/미등록/다른 아이 전환/가족 간 RLS 격리/실제 앱 동기화는 운영 배포 전 테스트 필요. 실제 서버와 GitHub는 변경하지 않음.

## v1.1 기존 서버 연결 (2026-11-29)
- 기존 Supabase 프로젝트 주소 및 활성 공개 anon 키를 설정. 비밀키 미포함.
- 첫 부모 계정 등록 및 기존 ensure_parent_family_setup RPC 호출 버튼 추가. 사용자가 화면에서 명시적으로 실행해야 계정/가족 등록 요청을 보냄.
- 실제 서버의 인증 사용자, 부모 프로필, 아이 기기는 현재 각각 0건. 로그인 및 가족 생성 실사용은 아직 검증되지 않음.
- 서버 기존 SELECT RLS 및 가족 소유자 확인 함수 확인. Security Advisor의 SECURITY DEFINER 실행 권한 경고는 별도 검토 필요.
- 기존 원본 Android ZIP, 기존 GitHub 파일, DB 구조와 데이터 변경 없음. 배포 전 인증/가족 간 격리/기기 등록 테스트 필요.
- 일회용 연결 코드는 아직 미구현. 아이 기기에 부모 로그인 정보를 저장하는 기존 구조는 권한 분리 후 사용 권장.
