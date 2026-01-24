# CRDT 기반 실시간 협업 편집 구현 요약

## 개요

Y.js 기반 CRDT(Conflict-free Replicated Data Type)를 활용한 실시간 협업 편집 기능 구현 작업 내용을 정리합니다.

---

## 1. 프론트엔드 구현 완료 사항

### 1.1 CRDT 클라이언트 싱글톤 (`crdtClient.ts`)

**파일 위치**: `ProjecTree-web/src/lib/crdtClient.ts`

WebSocket 기반 Y.js 동기화 클라이언트를 싱글톤 패턴으로 구현했습니다.

**주요 기능**:
- WebSocket 연결 관리 (연결/해제)
- Y.js 문서(`Y.Doc`) 관리
- Awareness (사용자 존재 인식) 지원
- 자동 재연결 로직

**핵심 코드 구조**:
```typescript
class CrdtClient {
  private static instance: CrdtClient | null = null;
  private doc: Y.Doc | null = null;
  private provider: WebsocketProvider | null = null;

  static getInstance(): CrdtClient;
  connect(roomId: string): { doc: Y.Doc; provider: WebsocketProvider };
  disconnect(): void;
  getDoc(): Y.Doc | null;
  getProvider(): WebsocketProvider | null;
}
```

### 1.2 노드 상세 CRDT 훅 (`useNodeDetailCrdt.ts`)

**파일 위치**: `ProjecTree-web/src/pages/workspace/hooks/useNodeDetailCrdt.ts`

노드 상세 정보 편집을 위한 CRDT 훅입니다.

**주요 기능**:
- 편집 모드 시작/종료 관리
- Y.js Map을 통한 실시간 필드 동기화
- 로컬 상태와 CRDT 상태 동기화
- 저장 시 서버 API 호출

**인터페이스**:
```typescript
interface UseNodeDetailCrdtOptions {
  nodeId: string | null;
  initialData: NodeDetailData | null;
  onSave?: (data: NodeDetailData) => Promise<void>;
}

interface UseNodeDetailCrdtReturn {
  isEditing: boolean;
  editData: NodeDetailData | null;
  startEdit: () => void;
  updateField: <K extends keyof NodeDetailData>(field: K, value: NodeDetailData[K]) => void;
  finishEdit: () => Promise<void>;
  cancelEdit: () => void;
}
```

### 1.3 노드 좌표 동기화

**파일 위치**: `ProjecTree-web/src/pages/workspace/WorkSpacePage.tsx`

React Flow 노드의 드래그 이동 시 좌표를 CRDT로 동기화합니다.

**구현 방식**:
- `onNodeDragStop` 이벤트에서 좌표 변경 감지
- Y.js Map에 `node:{nodeId}:position` 키로 좌표 저장
- 다른 클라이언트의 변경사항 실시간 반영

### 1.4 타입 시스템 정리

**수정된 파일들**:
- `StatusTag.tsx` - 상태 타입을 백엔드 API 스펙에 맞게 수정
- `TaskNode.tsx`, `EpicNode.tsx`, `StoryNode.tsx`, `ProjectNode.tsx`, `AdvancedNode.tsx` - 노드 데이터 타입 수정
- `mockData2.ts` - 목데이터 변환 로직 수정

**상태 타입 변경**:
```typescript
// Before (프론트엔드 자체 타입)
type Status = "pending" | "progress" | "completed";

// After (백엔드 API 스펙과 일치)
type NodeStatus = "TODO" | "IN_PROGRESS" | "DONE";
```

**카테고리 타입 변환**:
```typescript
// 백엔드 taskType → 프론트엔드 category
const taskTypeMap: Record<string, 'frontend' | 'backend'> = {
  FE: 'frontend',
  BE: 'backend',
};
```

---

## 2. 백엔드 구현 필요 사항 (Node.js)

### 2.1 Y.js WebSocket 서버 구축

**필요 패키지**:
```bash
npm install y-websocket yjs
```

**기본 서버 구현**:
```javascript
// server/crdt/websocket-server.js
const WebSocket = require('ws');
const { setupWSConnection } = require('y-websocket/bin/utils');

const wss = new WebSocket.Server({ port: 1234 });

wss.on('connection', (ws, req) => {
  // roomId 추출 (URL 쿼리 파라미터 또는 경로에서)
  const roomId = extractRoomId(req);

  setupWSConnection(ws, req, {
    docName: roomId,
    gc: true, // 가비지 컬렉션 활성화
  });
});

console.log('Y.js WebSocket 서버 실행 중: ws://localhost:1234');
```

### 2.2 인증 및 권한 관리

WebSocket 연결 시 JWT 토큰 검증이 필요합니다.

```javascript
// server/crdt/auth-middleware.js
const jwt = require('jsonwebtoken');

function authenticateWebSocket(ws, req) {
  const token = req.headers['authorization']?.split(' ')[1];

  if (!token) {
    ws.close(4001, 'Unauthorized');
    return null;
  }

  try {
    const decoded = jwt.verify(token, process.env.JWT_SECRET);
    return decoded;
  } catch (error) {
    ws.close(4001, 'Invalid token');
    return null;
  }
}
```

### 2.3 Room 관리

프로젝트/워크스페이스별 Room 분리가 필요합니다.

```javascript
// server/crdt/room-manager.js
class RoomManager {
  constructor() {
    this.rooms = new Map(); // roomId -> { doc, users }
  }

  joinRoom(roomId, userId, ws) {
    if (!this.rooms.has(roomId)) {
      this.rooms.set(roomId, { doc: new Y.Doc(), users: new Set() });
    }
    this.rooms.get(roomId).users.add(userId visita);
  }

  leaveRoom(roomId, userId) {
    const room = this.rooms.get(roomId);
    if (room) {
      room.users.delete(userId);
      if (room.users.size === 0) {
        // 일정 시간 후 room 정리 (옵션)
      }
    }
  }
}
```

### 2.4 영속성 (Persistence)

CRDT 문서를 데이터베이스에 저장하여 서버 재시작 시에도 데이터를 유지합니다.

```javascript
// server/crdt/persistence.js
const { LeveldbPersistence } = require('y-leveldb');

// LevelDB 사용 (또는 MongoDB, PostgreSQL 등)
const persistence = new LeveldbPersistence('./yjs-docs');

async function loadDocument(docName) {
  const persistedYdoc = await persistence.getYDoc(docName);
  return persistedYdoc;
}

async function saveDocument(docName, ydoc) {
  await persistence.storeUpdate(docName, Y.encodeStateAsUpdate(ydoc));
}
```

### 2.5 노드 데이터 API 엔드포인트

CRDT로 동기화된 데이터를 최종 저장하는 API가 필요합니다.

```javascript
// server/routes/nodes.js
router.patch('/nodes/:nodeId', async (req, res) => {
  const { nodeId } = req.params;
  const { position, data } = req.body;

  // 데이터베이스 업데이트
  await Node.update(nodeId, {
    position,
    data,
    updatedAt: new Date(),
  });

  res.json({ success: true });
});

router.patch('/nodes/:nodeId/detail', async (req, res) => {
  const { nodeId } = req.params;
  const { description, note, assignee } = req.body;

  await NodeDetail.update(nodeId, {
    description,
    note,
    assigneeId: assignee?.id,
    updatedAt: new Date(),
  });

  res.json({ success: true });
});
```

### 2.6 Awareness 브로드캐스트

사용자 커서/선택 상태를 다른 클라이언트에 전파합니다.

```javascript
// y-websocket이 기본적으로 Awareness를 처리하지만,
// 커스텀 데이터 추가 시:
awareness.setLocalStateField('user', {
  id: userId,
  name: userName,
  color: userColor,
  cursor: { x, y },
  selectedNodeId: nodeId,
});
```

---

## 3. 환경 설정

### 3.1 프론트엔드 환경변수

```env
# .env
VITE_CRDT_WS_URL=ws://localhost:1234
VITE_API_BASE_URL=http://localhost:3000
```

### 3.2 백엔드 환경변수

```env
# .env
CRDT_WS_PORT=1234
JWT_SECRET=your-secret-key
DATABASE_URL=postgresql://...
LEVELDB_PATH=./yjs-docs
```

---

## 4. 테스트 체크리스트

### 프론트엔드
- [x] StatusTag 타입 오류 수정
- [x] 노드 상태 표시 (TODO, IN_PROGRESS, DONE)
- [x] 노드 카테고리 표시 (frontend, backend)
- [ ] CRDT 연결 상태 표시
- [ ] 다중 사용자 동시 편집 테스트
- [ ] 연결 끊김 시 재연결 테스트

### 백엔드
- [ ] WebSocket 서버 기본 동작
- [ ] 인증 미들웨어
- [ ] Room 생성/삭제
- [ ] 문서 영속성
- [ ] API 엔드포인트

---

## 5. 참고 자료

- [Y.js 공식 문서](https://docs.yjs.dev/)
- [y-websocket GitHub](https://github.com/yjs/y-websocket)
- [CRDT 개념 설명](https://crdt.tech/)
- [React Flow 공식 문서](https://reactflow.dev/)

---

## 6. 파일 구조

```
ProjecTree-web/
├── src/
│   ├── lib/
│   │   └── crdtClient.ts          # CRDT 클라이언트 싱글톤
│   ├── pages/workspace/
│   │   ├── hooks/
│   │   │   └── useNodeDetailCrdt.ts  # 노드 상세 CRDT 훅
│   │   ├── components/
│   │   │   ├── Canvas/
│   │   │   │   └── nodes/         # 노드 컴포넌트들
│   │   │   └── NodeDetailSidebar/ # 노드 상세 사이드바
│   │   ├── constants/
│   │   │   └── mockData2.ts       # 목데이터 (types2 기반)
│   │   └── WorkSpacePage.tsx      # 메인 워크스페이스 페이지
│   └── components/custom/
│       └── StatusTag.tsx          # 상태 태그 컴포넌트

ProjecTree-server/ (구현 필요)
├── src/
│   ├── crdt/
│   │   ├── websocket-server.js    # Y.js WebSocket 서버
│   │   ├── auth-middleware.js     # 인증 미들웨어
│   │   ├── room-manager.js        # Room 관리
│   │   └── persistence.js         # 문서 영속성
│   └── routes/
│       └── nodes.js               # 노드 API 라우트
```

---

*마지막 업데이트: 2026-01-25*
