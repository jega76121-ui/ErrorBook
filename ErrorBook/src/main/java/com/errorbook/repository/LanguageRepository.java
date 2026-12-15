package com.errorbook.repository;

import com.errorbook.entity.ProgrammingLanguage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LanguageRepository extends JpaRepository<ProgrammingLanguage, Long> {

    List<ProgrammingLanguage> findAllByOrderByNameAsc();

    Optional<ProgrammingLanguage> findByNameIgnoreCase(String name);
}
