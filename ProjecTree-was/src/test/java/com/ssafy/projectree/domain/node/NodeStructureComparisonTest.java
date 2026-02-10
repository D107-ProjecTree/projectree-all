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

    @Autowired
    private NodeRepository nodeRepository;

    @Autowired
    private NodeTreeRepository nodeTreeRepository;

    @Autowired
    private SelfReferencingNodeRepository selfReferencingNodeRepository;

    @Autowired
    private jakarta.persistence.EntityManager entityManager;

    private static final int DEPTH = 4;
    private static final int BRANCHING_FACTOR = 4;

    @Test
    @Transactional
    public void comparePerformanceWithMassiveData() {
        // 1. 타겟 트리 데이터 생성 (측정 대상)
        System.out.println("=== 측정용 타겟 트리 데이터 생성 시작 ===");
        
        EpicNode targetClosureRoot = EpicNode.builder().name("TARGET_ROOT_CLOSURE").build();
        nodeRepository.save(targetClosureRoot);
        saveNodeTree(targetClosureRoot, targetClosureRoot, 0);
        generateClosureTree(targetClosureRoot, 1);

        SelfReferencingNode targetSelfRoot = SelfReferencingNode.builder().name("TARGET_ROOT_SELF").build();
        selfReferencingNodeRepository.save(targetSelfRoot);
        generateSelfReferencingTree(targetSelfRoot, 1);

        entityManager.flush();
        entityManager.clear();
        System.out.println("=== 준비 완료 (영속성 컨텍스트 초기화됨) ===");

        // --- 성능 측정 시작 ---

        // [1] 모든 후손 조회 (Descendants)
        System.out.println("\n[1] 모든 후손 조회 성능 비교 (2,000만 건 환경)");
        
        long startClosureDesc = System.nanoTime();
        List<NodeTree> closureDescendants = nodeTreeRepository.findAllByAncestor(
                nodeRepository.findById(targetClosureRoot.getId()).get());
        long endClosureDesc = System.nanoTime();
        System.out.println("Closure Table (Index Scan): " + (endClosureDesc - startClosureDesc) / 1_000_000.0 + "ms (Count: " + closureDescendants.size() + ")");

        long startSelfDesc = System.nanoTime();
        List<SelfReferencingNode> selfDescendants = selfReferencingNodeRepository.findAllDescendants(targetSelfRoot.getId());
        long endSelfDesc = System.nanoTime();
        System.out.println("Self-Referencing (Recursive CTE): " + (endSelfDesc - startSelfDesc) / 1_000_000.0 + "ms (Count: " + selfDescendants.size() + ")");

        // [2] 리프 노드의 조상 조회 (Ancestors)
        System.out.println("\n[2] 리프 노드의 조상 조회 성능 비교");

        Node closureLeaf = nodeTreeRepository.findAllByAncestor(targetClosureRoot).stream()
                .filter(nt -> nt.getDepth() == DEPTH).findFirst().get().getDescendant();
        
        long startClosureAnc = System.nanoTime();
        List<NodeTree> closureAncestors = nodeTreeRepository.findAllByDescendant(closureLeaf);
        long endClosureAnc = System.nanoTime();
        System.out.println("Closure Table (Index Scan): " + (endClosureAnc - startClosureAnc) / 1_000_000.0 + "ms (Count: " + closureAncestors.size() + ")");

        SelfReferencingNode selfLeaf = selfReferencingNodeRepository.findAllDescendants(targetSelfRoot.getId()).stream()
                .filter(n -> n.getName().contains("Child " + DEPTH)) // 리프 노드 조건
                .findFirst().orElseThrow();

        long startSelfAnc = System.nanoTime();
        List<SelfReferencingNode> selfAncestors = selfReferencingNodeRepository.findAncestors(selfLeaf.getId());
        long endSelfAnc = System.nanoTime();
        System.out.println("Self-Referencing (Recursive CTE): " + (endSelfAnc - startSelfAnc) / 1_000_000.0 + "ms (Count: " + selfAncestors.size() + ")");
    }

    private void generateClosureTree(Node parent, int currentDepth) {
        if (currentDepth > DEPTH) return;
        for (int i = 0; i < BRANCHING_FACTOR; i++) {
            EpicNode child = EpicNode.builder().name("Child " + currentDepth + "-" + i).build();
            nodeRepository.save(child);
            List<NodeTree> ancestorTrees = nodeTreeRepository.findAllByDescendant(parent);
            for (NodeTree ancestorTree : ancestorTrees) {
                saveNodeTree(ancestorTree.getAncestor(), child, ancestorTree.getDepth() + 1);
            }
            saveNodeTree(child, child, 0);
            generateClosureTree(child, currentDepth + 1);
        }
    }

    private void saveNodeTree(Node ancestor, Node descendant, int depth) {
        nodeTreeRepository.save(NodeTree.builder().ancestor(ancestor).descendant(descendant).depth(depth).build());
    }

    private void generateSelfReferencingTree(SelfReferencingNode parent, int currentDepth) {
        if (currentDepth > DEPTH) return;
        for (int i = 0; i < BRANCHING_FACTOR; i++) {
            SelfReferencingNode child = SelfReferencingNode.builder()
                    .name("Child " + currentDepth + "-" + i)
                    .parent(parent)
                    .build();
            selfReferencingNodeRepository.save(child);
            generateSelfReferencingTree(child, currentDepth + 1);
        }
    }
}
