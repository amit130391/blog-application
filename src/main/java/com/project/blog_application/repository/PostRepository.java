package com.project.blog_application.repository;

import com.project.blog_application.entity.Post;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface PostRepository extends JpaRepository<Post, Long>,
        JpaSpecificationExecutor<Post> {

    List<Post> findByIsPublishedTrue();

    /*@Query(
            value = """
        SELECT DISTINCT p
        FROM Post p
        LEFT JOIN p.tags t
        WHERE p.isPublished = true

        AND (:authorId IS NULL OR p.author.id = :authorId)
        AND (:tagIds IS NULL OR t.id IN :tagIds)
        AND (:fromDate IS NULL OR p.publishedAt >= :fromDate)
        AND (:toDate IS NULL OR p.publishedAt <= :toDate)

        AND (
            :searchTerm IS NULL
            OR LOWER(p.title) LIKE LOWER(CONCAT('%', :searchTerm, '%'))
            OR LOWER(p.content) LIKE LOWER(CONCAT('%', :searchTerm, '%'))
            OR LOWER(p.author.name) LIKE LOWER(CONCAT('%', :searchTerm, '%'))
            OR LOWER(t.name) LIKE LOWER(CONCAT('%', :searchTerm, '%'))
        )
        """,
            countQuery = """
        SELECT COUNT(DISTINCT p.id)
        FROM Post p
        LEFT JOIN p.tags t
        WHERE p.isPublished = true

        AND (:authorId IS NULL OR p.author.id = :authorId)
        AND (:tagIds IS NULL OR t.id IN :tagIds)
        AND (:fromDate IS NULL OR p.publishedAt >= :fromDate)
        AND (:toDate IS NULL OR p.publishedAt <= :toDate)

        AND (
            :searchTerm IS NULL
            OR LOWER(p.title) LIKE LOWER(CONCAT('%', :searchTerm, '%'))
            OR LOWER(p.content) LIKE LOWER(CONCAT('%', :searchTerm, '%'))
            OR LOWER(p.author.name) LIKE LOWER(CONCAT('%', :searchTerm, '%'))
            OR LOWER(t.name) LIKE LOWER(CONCAT('%', :searchTerm, '%'))
        )
        """
    )
    Page<Post> filterPublishedPosts(
            @Param("authorId") Long authorId,
            @Param("tagIds") List<Long> tagIds,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate,
            @Param("searchTerm") String searchTerm,
            Pageable pageable
    );*/

    @EntityGraph(attributePaths = {"author"})
    Page<Post> findAll(Specification<Post> specification, Pageable pageable);


}