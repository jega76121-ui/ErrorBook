package com.errorbook.repository;

import com.errorbook.entity.ProgrammingError;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ErrorRepository extends JpaRepository<ProgrammingError, Long>, JpaSpecificationExecutor<ProgrammingError> {

    @Override
    @EntityGraph(attributePaths = {"language", "category"})
    Page<ProgrammingError> findAll(Specification<ProgrammingError> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"language", "category", "relatedErrors", "relatedErrors.language"})
    Optional<ProgrammingError> findWithDetailsById(Long id);

    @Query("select count(e) from ProgrammingError e where e.language.id = :languageId")
    long countByLanguageId(@Param("languageId") Long languageId);

    @Query("select count(e) from ProgrammingError e where e.category.id = :categoryId")
    long countByCategoryId(@Param("categoryId") Long categoryId);

    @Query("select coalesce(sum(e.viewCount), 0) from ProgrammingError e")
    long sumViewCount();

    @Modifying(flushAutomatically = true)
    @Query("update ProgrammingError e set e.viewCount = e.viewCount + 1 where e.id = :id")
    int incrementViewCount(@Param("id") Long id);

    @Modifying(flushAutomatically = true)
    @Query(value = "DELETE FROM related_errors WHERE related_error_id = :id", nativeQuery = true)
    int deleteReferencesTo(@Param("id") Long id);
}
