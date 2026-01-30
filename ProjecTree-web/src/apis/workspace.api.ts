import { wasApiClient } from '@/apis/client';
import type {
  ApiNode,
  NodeDetailData,
} from '@/pages/workspace/components/NodeDetailSidebar/types';

// ===== 워크스페이스 트리 조회 =====

/** 워크스페이스 트리 조회 응답 타입 */
export interface WorkspaceTreeResponse {
  message: string;
  isSuccess: boolean;
  code: number;
  data: {
    tree: ApiNode[];
  };
}

/**
 * [워크스페이스 API] 워크스페이스 노드 트리 조회
 * @param workspaceId - 워크스페이스 ID
 */
export const getWorkspaceTree = async (
  workspaceId: number
): Promise<ApiNode[]> => {
  const response = await wasApiClient.get<WorkspaceTreeResponse>(
    `/workspaces/${workspaceId}`
  );
  return response.data.data.tree;
};

// ===== 노드 상세정보 조회 =====

/** 노드 상세정보 조회 응답 타입 */
export interface NodeDetailResponse {
  message: string;
  data: NodeDetailData;
  code: number;
  success: boolean;
}

/**
 * [노드 API] 노드 상세정보 조회
 * @param nodeId - 노드 ID
 */
export const getNodeDetail = async (
  nodeId: number
): Promise<NodeDetailData> => {
  const response = await wasApiClient.get<NodeDetailResponse>(
    `/nodes/${nodeId}`
  );
  return response.data.data;
};

// ===== 노드 후보 생성 (AI 추천) =====

import type { Candidate } from '@/pages/workspace/components/NodeDetailSidebar/types';

/** 노드 후보 생성 응답 타입 */
export interface NodeCandidatesResponse {
  message: string;
  data: {
    candidates: Array<{
      name: string;
      description: string;
    }>;
  };
  code: number;
  success: boolean;
}

/**
 * [노드 API] AI 노드 후보 생성
 * @param nodeId - 부모 노드 ID
 */
export const generateNodeCandidates = async (
  nodeId: number
): Promise<Candidate[]> => {
  const response = await wasApiClient.post<NodeCandidatesResponse>(
    `/nodes/${nodeId}/candidates`
  );
  console.log(response);
  // API 응답에서 id, taskType이 없으므로 클라이언트에서 임시 생성
  return response.data.data.candidates.map((c, index) => ({
    ...c,
    id: Date.now() + index,
    taskType: null,
  }));
};

// ===== 워크스페이스 생성 =====

export interface CreateWorkspaceRequest {
  workspaceName: string;
  workspaceKey: string;
  domain: string;
  purpose: string;
  serviceType: string;
  subject: string;
  startDate: Date | null;
  endDate: Date | null;
  specFiles: File[];
  techStacks: string[];
  epics: Array<{ id: string; name: string; description: string }>;
  teamMembers: Array<{ email: string; role: string }>;
}

export interface WorkspaceResponse {
  status: string;
  data: {
    workspaceId: string;
    // 필요한 다른 응답 데이터 추가 가능
  };
}

/**
 * [워크스페이스 API] 워크스페이스 생성
 * @param data - 워크스페이스 생성 정보
 */
export const createWorkspace = async (data: CreateWorkspaceRequest) => {
  // 파일이 포함되어 있으므로 FormData 사용
  const formData = new FormData();

  formData.append('workspaceName', data.workspaceName);
  formData.append('workspaceKey', data.workspaceKey);
  formData.append('domain', data.domain);
  formData.append('purpose', data.purpose);
  formData.append('serviceType', data.serviceType);
  formData.append('subject', data.subject);
  if (data.startDate)
    formData.append('startDate', data.startDate.toISOString());
  if (data.endDate) formData.append('endDate', data.endDate.toISOString());

  // 배열 데이터 처리
  data.techStacks.forEach((stack) => formData.append('techStacks', stack));
  formData.append('epics', JSON.stringify(data.epics));
  formData.append('teamMembers', JSON.stringify(data.teamMembers));

  // 파일 처리
  data.specFiles.forEach((file) => formData.append('specFiles', file));

  const response = await wasApiClient.post<WorkspaceResponse>(
    '/api/workspaces',
    formData,
    {
      headers: {
        'Content-Type': 'multipart/form-data',
      },
    }
  );

  return response.data;
};
