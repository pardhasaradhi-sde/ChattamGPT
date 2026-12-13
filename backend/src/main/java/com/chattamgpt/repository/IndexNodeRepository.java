package com.chattamgpt.repository;

import com.chattamgpt.entity.IndexNode;
import com.chattamgpt.enums.NodeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface IndexNodeRepository extends JpaRepository<IndexNode, Long> {
    List<IndexNode> findByDocumentId(Long documentId);
    List<IndexNode> findByDocumentIdAndNodeType(Long documentId, NodeType nodeType);
    List<IndexNode> findByParentId(Long parentId);

    @Query("SELECT n FROM IndexNode n WHERE n.document.id = :docId AND " +
           "(LOWER(n.title) LIKE %:term% OR LOWER(n.content) LIKE %:term% OR LOWER(n.summary) LIKE %:term%)")
    List<IndexNode> searchByTerm(@Param("docId") Long documentId, @Param("term") String term);

    @Query("SELECT n FROM IndexNode n WHERE n.document.id IN :docIds AND " +
           "(LOWER(n.title) LIKE %:term% OR LOWER(n.content) LIKE %:term% OR LOWER(n.summary) LIKE %:term%)")
    List<IndexNode> searchByTermInDocuments(@Param("docIds") List<Long> documentIds, @Param("term") String term);
}
