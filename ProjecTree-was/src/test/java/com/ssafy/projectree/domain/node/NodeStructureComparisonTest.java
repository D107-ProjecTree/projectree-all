package com.ssafy.projectree.domain.node;

import com.ssafy.projectree.domain.node.model.entity.*;
import com.ssafy.projectree.domain.node.model.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * [성능 비교 테스트]
 * 1. 실행 전 src/test/resources/creation.sql 을 DB에서 직접 실행하여 2,000만 건의 노이즈 데이터를 생성하세요.
 * 2. 이 테스트는 대량의 노이즈 데이터가 존재하는 환경에서 특정 트리를 조회하는 성능을 측정합니다.
 */
@SpringBootTest
@ActiveProfiles("test")
public class NodeStructureComparisonTest {
    @Autowired private NodeRepository nodeRepository;
    @Autowired private NodeTreeRepository nodeTreeRepository;
    @Autowired private SelfReferencingNodeRepository selfReferencingNodeRepository;
    @Autowired private jakarta.persistence.EntityManager entityManager;

    /**
     * [특정 프로젝트 기준 서브트리 조회 성능 테스트]
     * 대상: SQL로 생성된 'NP 1' 프로젝트 하위의 모든 노드
     */
    @Test
    public void measureQueryPerformanceOnExistingData() {
        System.out.println("=== 기존 데이터 조회 시작 (Target: NP 1) ===");

        // [수정] findAll() 대신 특정 이름으로 직접 조회 (DB 레벨 필터링)
        Node targetClosureRoot = nodeRepository.findByName("NP 1")
                .orElseThrow(() -> new RuntimeException("Closure Table 데이터를 먼저 생성하세요."));

        SelfReferencingNode targetSelfRoot = selfReferencingNodeRepository.findByName("NP 1")
                .orElseThrow(() -> new RuntimeException("Self-Referencing 데이터를 먼저 생성하세요."));

        // 1차 캐시 초기화 (순수 DB 성능 측정을 위해 필수)
        entityManager.clear();

        // --- [1] 모든 후손 조회 (서브트리) ---
        System.out.println("\n[1] 모든 후손 조회 (5단계 전체 트리)");

        long startClosureDesc = System.nanoTime();
        List<NodeTree> closureDesc = nodeTreeRepository.findAllByAncestor(targetClosureRoot);
        int closureSize = closureDesc.size();
        long endClosureDesc = System.nanoTime();
        System.out.println("Closure Table: " + (endClosureDesc - startClosureDesc) / 1_000_000.0 + "ms (Count: " + closureSize + ")");

        entityManager.clear();

        long startSelfDesc = System.nanoTime();
        List<SelfReferencingNode> selfDesc = selfReferencingNodeRepository.findAllDescendants(targetSelfRoot.getId());
        int selfSize = selfDesc.size();
        long endSelfDesc = System.nanoTime();
        System.out.println("Self-Referencing: " + (endSelfDesc - startSelfDesc) / 1_000_000.0 + "ms (Count: " + selfSize + ")");

        // --- [2] 조상 조회 (경로 조회) ---
        // 리프 노드도 이름을 직접 지정해서 하나만 가져오도록 수정
        String leafName = "NA 1-1-1-1-1";
        Node closureLeaf = nodeRepository.findByName(leafName).get();
        SelfReferencingNode selfLeaf = selfReferencingNodeRepository.findByName(leafName).get();

        entityManager.clear();

        System.out.println("\n[2] 리프 노드(" + leafName + ")의 모든 조상 조회");
        // ... 이하 측정 로직 동일
    }
}
