package com.ssafy.projectree.domain.node.usecase;

import com.ssafy.projectree.domain.ai.service.InferenceService;
import com.ssafy.projectree.domain.member.model.repository.MemberRepository;
import com.ssafy.projectree.domain.node.model.entity.Candidate;
import com.ssafy.projectree.domain.node.model.repository.CandidateRepository;
import com.ssafy.projectree.domain.node.model.repository.NodeRepository;
import com.ssafy.projectree.domain.node.model.repository.NodeTreeRepository;
import com.ssafy.projectree.domain.tech.model.repository.NodeTechStackRepository;
import com.ssafy.projectree.domain.tech.model.repository.TechStackInfoRepository;
import com.ssafy.projectree.domain.tech.model.repository.TechVocabularyRepository;
import com.ssafy.projectree.domain.workspace.model.repository.TeamRepository;
import com.ssafy.projectree.global.api.code.ErrorCode;
import com.ssafy.projectree.global.exception.BusinessLogicException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class NodeServiceImplTest {

    @InjectMocks
    private NodeServiceImpl nodeService;

    @Mock
    private InferenceService inferenceService;
    @Mock
    private NodeRepository nodeRepository;
    @Mock
    private MemberRepository memberRepository;
    @Mock
    private CandidateRepository candidateRepository;
    @Mock
    private NodeTreeRepository nodeTreeRepository;
    @Mock
    private NodeCrdtService nodeCrdtService;
    @Mock
    private NodeTechStackRepository nodeTechStackRepository;
    @Mock
    private TechStackInfoRepository techStackInfoRepository;
    @Mock
    private TechVocabularyRepository techVocabularyRepository;
    @Mock
    private TeamRepository teamRepository;

    @Test
    @DisplayName("후보 노드 삭제 성공 테스트")
    void deleteCandidate_Success() {
        // given
        Long candidateId = 1L;
        Candidate candidate = Candidate.builder()
                .id(candidateId)
                .name("Test Candidate")
                .build();

        given(candidateRepository.findById(candidateId)).willReturn(Optional.of(candidate));

        // when
        nodeService.deleteCandidate(candidateId);

        // then
        verify(candidateRepository, times(1)).findById(candidateId);
        verify(candidateRepository, times(1)).delete(candidate);
    }

    @Test
    @DisplayName("후보 노드 삭제 실패 테스트 - 존재하지 않는 후보 노드")
    void deleteCandidate_NotFound() {
        // given
        Long candidateId = 1L;
        given(candidateRepository.findById(anyLong())).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> nodeService.deleteCandidate(candidateId))
                .isInstanceOf(BusinessLogicException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.CANDIDATE_NOT_FOUND_ERROR);

        verify(candidateRepository, times(1)).findById(candidateId);
        verify(candidateRepository, times(0)).delete(any(Candidate.class));
    }
}
