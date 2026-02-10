package com.ssafy.projectree.domain.node.model.repository;

import com.ssafy.projectree.domain.node.model.entity.SelfReferencingNode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SelfReferencingNodeRepository extends JpaRepository<SelfReferencingNode, Long> {
    Optional<SelfReferencingNode> findByName(String name);
    // Recursive retrieval using parent relationship is usually done in application logic 
    // unless using native query with CTE.
    @Query(value = "WITH RECURSIVE node_path AS (" +
            "  SELECT * FROM self_referencing_node WHERE id = :nodeId" +
            "  UNION ALL" +
            "  SELECT n.* FROM self_referencing_node n" +
            "  INNER JOIN node_path np ON n.parent_id = np.id" +
            ") SELECT * FROM node_path", nativeQuery = true)
    List<SelfReferencingNode> findAllDescendants(@Param("nodeId") Long nodeId);

    @Query(value = "WITH RECURSIVE node_path AS (" +
            "  SELECT * FROM self_referencing_node WHERE id = :nodeId" +
            "  UNION ALL" +
            "  SELECT n.* FROM self_referencing_node n" +
            "  INNER JOIN node_path np ON n.id = np.parent_id" +
            ") SELECT * FROM node_path", nativeQuery = true)
    List<SelfReferencingNode> findAncestors(@Param("nodeId") Long nodeId);
}
