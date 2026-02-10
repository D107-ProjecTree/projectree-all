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
        System.out.println("=== [성능 측정 시작] Target: NP 1 & NA 1-1-1-1-1 ===");

        // 1. 타겟 식별
        Node closureRoot = nodeRepository.findByName("NP 1").get();
        SelfReferencingNode selfRoot = selfReferencingNodeRepository.findByName("NP 1").get();
        String leafName = "NA 1-1-1-1-1";
        Node closureLeaf = nodeRepository.findByName(leafName).get();
        SelfReferencingNode selfLeaf = selfReferencingNodeRepository.findByName(leafName).get();

        // 결과 저장용 변수
        double closureDescTime, selfDescTime, closureAncTime, selfAncTime;
        int descCount, ancCount;

        // --- [1] 모든 후손 조회 (Subtree) ---
        entityManager.clear();
        long start = System.nanoTime();
        descCount = nodeTreeRepository.findAllByAncestor(closureRoot).size();
        closureDescTime = (System.nanoTime() - start) / 1_000_000.0;

        entityManager.clear();
        start = System.nanoTime();
        selfReferencingNodeRepository.findAllDescendants(selfRoot.getId()).size();
        selfDescTime = (System.nanoTime() - start) / 1_000_000.0;


        // --- [2] 모든 조상 조회 (Path) ---
        entityManager.clear();
        start = System.nanoTime();
        ancCount = nodeTreeRepository.findAllByDescendant(closureLeaf).size();
        closureAncTime = (System.nanoTime() - start) / 1_000_000.0;

        entityManager.clear();
        start = System.nanoTime();
        selfReferencingNodeRepository.findAncestors(selfLeaf.getId()).size();
        selfAncTime = (System.nanoTime() - start) / 1_000_000.0;

        // --- [3] 최종 리포트 출력 ---
        printSummaryTable(closureDescTime, selfDescTime, closureAncTime, selfAncTime, descCount, ancCount);
    }

    private void printSummaryTable(double cDesc, double sDesc, double cAnc, double sAnc, int dCount, int aCount) {
        System.out.println("\n" + "=".repeat(70));
        System.out.println("           PROJECTREE HIERARCHY PERFORMANCE BENCHMARK REPORT");
        System.out.println("-".repeat(70));
        System.out.printf("%-25s | %-15s | %-15s | %-10s\n", "Metric (Unit: ms)", "Closure Table", "Self-Ref (CTE)", "Factor");
        System.out.println("-".repeat(70));

        System.out.printf("%-25s | %-12.2f ms | %-12.2f ms | %-1.1fx Faster\n",
                "Subtree (Descendants)", cDesc, sDesc, sDesc / cDesc);
        System.out.printf("%-25s | %-12.2f ms | %-12.2f ms | %-1.1fx Faster\n",
                "Path (Ancestors)", cAnc, sAnc, sAnc / cAnc);

        System.out.println("-".repeat(70));
        System.out.printf("Total Sample Data: Descendants (%d nodes), Path (%d nodes)\n", dCount, aCount);
        System.out.println("=".repeat(70) + "\n");
    }
}
