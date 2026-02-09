# 폴더 구조 리팩토링 변동사항 (비교 기준: origin/fe-dev)

## 1) 개요

이번 리팩토링은 `pages`에는 **페이지 컴포넌트만** 두고, 실제 기능 구현(컴포넌트/훅/유틸/스토어 등)은 `features`로 이동하는 구조로 정리했습니다.
기준 비교는 원격 브랜치 `origin/fe-dev`와 현재 브랜치의 차이를 기준으로 작성합니다.

## 2) 핵심 구조 변화

- **pages 경량화**
  - `src/pages/private/*`, `src/pages/public/*`에는 **페이지 컴포넌트만** 남김
  - 페이지 내부에 있던 기능/서브컴포넌트 폴더 제거

- **features 기능 분리**
  - 도메인별로 `src/features/*` 하위에 기능 단위를 모음
  - 예: `workspace-*`, `landing`, `userOnboarding`, `workspaceLounge`

- **공통 기능 정리**
  - `workspace-core`에 타입/CRDT/스토어/유틸/상수(mock 포함) 통합
  - 공용 컴포넌트/훅/유틸/스토어/스타일은 `src/shared`로 통합
  - shadcn/ui 기본 경로(`src/components/ui`)는 유지
  - MSW 용도인 `src/mocks`는 유지

- **라우터 분리**
  - public/private 라우트를 분리 관리
  - `publicRoutes` + `privateRoutes`를 `router.tsx`에서 병합

## 3) 주요 이동/변경 내역

- **Landing**
  - `pages/public/LandingPage/*` → `features/landing/*`
  - `pages/public/LandingPage.tsx`는 `features/landing` 사용

- **User Onboarding**
  - `pages/private/user-onboarding/*` → `features/userOnboarding/*`
  - `pages/private/UserOnboardingPage.tsx`는 `features/userOnboarding` 사용

- **Workspace (메인)**
  - `pages/private/workspace/*`의 기능 폴더 전부 제거
  - `features/workspace-*`로 기능 분리
    - `workspace-canvas`, `workspace-header`, `workspace-feature-spec`, `workspace-tech-status`, `workspace-node-detail`, `workspace-aside`, `workspace-voicechat`
  - `workspace-core`에 타입/스토어/CRDT/유틸/상수(mock) 통합

- **Workspace Lounge**
  - `pages/private/workspace-lounge/*` → `features/workspaceLounge/*`
  - `pages/private/WorkspaceLoungePage.tsx`는 `features/workspaceLounge` 사용

- **Workspace Onboarding**
  - `pages/private/workspace-onboarding/*` → `features/workspace-onboarding/*`
  - `pages/private/WorkspaceOnboardingPage.tsx`는 `features/workspace-onboarding` 사용

- **공통/기타**
  - `shared/components`로 공통 UI 컴포넌트 이동
  - `src/lib`, `src/stores`, `src/styles` → `src/shared/{lib,stores,styles}`
  - `routes/publicRoutes.tsx`의 페이지 경로를 **새 pages 경로로 정리**
  - `routes/privateRoutes.tsx` 신설하여 private 라우트 분리

## 4) 앞으로 지켜야 할 컨벤션

### 4-1. 폴더 구조

- `pages`: **라우팅되는 페이지 컴포넌트만** 존재
- `features`: **도메인 기능** 단위로 구성
- `shared`: **도메인 독립적인 공용 컴포넌트/훅/유틸/스토어/상수/스타일**

### 4-2. Import 규칙

- **pages 내부에서 기능 구현을 직접 두지 않음**
- **features에서 pages 참조 금지** (순환 의존 및 구조 역전 방지)
- **alias 사용 권장**
  - 예: `@/features/workspace-core`, `@/pages/private/WorkSpacePage`
- **라우트 파일은 분리 유지**
  - `publicRoutes.tsx`에는 public 라우트만
  - `privateRoutes.tsx`에는 private 라우트만
- **shared import 규칙**
  - `@/lib`, `@/stores`, `@/styles` 사용 금지
  - `@/shared/lib`, `@/shared/stores`, `@/shared/styles`로 통일

### 4-3. Barrel Export (index.ts)

- `features/*/index.ts`를 진입점으로 사용
- 페이지에서는 `features`의 `index.ts`를 통해 가져오기 권장
  - 예: `import { TreeCanvas } from '@/features/workspace-canvas';`

### 4-4. 타입/상수 위치

- 도메인 공통 타입/상수는 `workspace-core` 등 **코어 feature**에 위치
- mock 데이터도 feature 내부로 통합 (pages에 두지 않음)

### 4-5. shared 운영 규칙

- `shared/lib`: 전역 유틸, 공통 헬퍼 함수 (예: `cn`, `parseJwt`)
- `shared/stores`: 전역 상태 (인증/유저 등 도메인 공통)
- `shared/styles`: 전역 스타일/디자인 시스템 엔트리 (예: `index.css`)
- `components`(shadcn/ui)는 `src/components/ui` 유지
- `mocks`는 MSW 전용 폴더로 유지

## 5) 체크리스트 (새 작업 시)

- [ ] 새 페이지 컴포넌트는 `src/pages`에만 생성
- [ ] 기능 컴포넌트/훅/유틸/스토어는 `src/features`에 생성
- [ ] pages → features만 의존하도록 유지
- [ ] alias 경로로 import 통일
- [ ] feature 내부에서는 index.ts를 통한 export 유지
- [ ] 공용 코드(훅/유틸/스토어/스타일)는 `shared`에 위치

## 6) 참고

현재 리팩토링은 기능 분리/경로 정리가 완료된 상태이며,
이후 단계로 lint/build 에러 정리 및 타입 안정화 작업이 남아 있습니다.
