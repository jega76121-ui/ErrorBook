package com.errorbook.service;

import com.errorbook.dto.ErrorDetailDto;
import com.errorbook.dto.ErrorRequest;
import com.errorbook.dto.ErrorSummaryDto;
import com.errorbook.dto.PageResponse;
import com.errorbook.entity.Category;
import com.errorbook.entity.ProgrammingError;
import com.errorbook.entity.ProgrammingLanguage;
import com.errorbook.exception.ResourceNotFoundException;
import com.errorbook.repository.CategoryRepository;
import com.errorbook.repository.ErrorRepository;
import com.errorbook.repository.ErrorSpecifications;
import com.errorbook.repository.LanguageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

@Service
public class ErrorService {

    private static final Logger log = LoggerFactory.getLogger(ErrorService.class);
    private static final int MAX_PAGE_SIZE = 100;

    private final ErrorRepository errorRepository;
    private final LanguageRepository languageRepository;
    private final CategoryRepository categoryRepository;

    public ErrorService(ErrorRepository errorRepository, LanguageRepository languageRepository, CategoryRepository categoryRepository) {
        this.errorRepository = errorRepository;
        this.languageRepository = languageRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional
    public PageResponse<ErrorSummaryDto> search(String query, Long languageId, Long categoryId, String sort, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE), toSort(sort));
        Page<ProgrammingError> result = errorRepository.findAll(ErrorSpecifications.filter(query, languageId, categoryId), pageable);
        return PageResponse.of(result.map(ErrorMapper::toSummary));
    }

    /** Loads one error. When trackView is true the view counter (used for "popular errors") goes up by one. */
    @Transactional
    public ErrorDetailDto getById(Long id, boolean trackView) {
        if (trackView && errorRepository.existsById(id)) {
            errorRepository.incrementViewCount(id);
        }
        ProgrammingError error = errorRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Error " + id + " was not found."));
        return ErrorMapper.toDetail(error);
    }

    @Transactional
    public ErrorDetailDto create(ErrorRequest request) {
        ProgrammingError error = new ProgrammingError();
        apply(error, request, null);
        ProgrammingError saved = errorRepository.saveAndFlush(error);
        log.info("Created error #{} '{}'", saved.getId(), saved.getTitle());
        return ErrorMapper.toDetail(saved);
    }

    @Transactional
    public ErrorDetailDto update(Long id, ErrorRequest request) {
        ProgrammingError error = errorRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Error " + id + " was not found."));
        apply(error, request, id);
        ProgrammingError saved = errorRepository.saveAndFlush(error);
        log.info("Updated error #{} '{}'", saved.getId(), saved.getTitle());
        return ErrorMapper.toDetail(saved);
    }

    @Transactional
    public void delete(Long id) {
        if (!errorRepository.existsById(id)) {
            throw new ResourceNotFoundException("Error " + id + " was not found.");
        }
        errorRepository.deleteReferencesTo(id);
        errorRepository.deleteById(id);
        log.info("Deleted error #{}", id);
    }

    private void apply(ProgrammingError error, ErrorRequest request, Long selfId) {
        ProgrammingLanguage language = languageRepository.findById(request.languageId())
                .orElseThrow(() -> new ResourceNotFoundException("Language " + request.languageId() + " was not found."));
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category " + request.categoryId() + " was not found."));

        Set<Long> relatedIds = new LinkedHashSet<>();
        if (request.relatedErrorIds() != null) {
            request.relatedErrorIds().stream().filter(Objects::nonNull).forEach(relatedIds::add);
        }
        if (selfId != null) {
            relatedIds.remove(selfId);
        }
        List<ProgrammingError> related = relatedIds.isEmpty() ? List.of() : errorRepository.findAllById(relatedIds);
        if (related.size() != relatedIds.size()) {
            throw new ResourceNotFoundException("One or more related errors no longer exist.");
        }

        error.setTitle(request.title().trim());
        error.setErrorMessage(request.errorMessage().trim());
        error.setKeywords(blankToNull(request.keywords()));
        error.setDescription(request.description().trim());
        error.setCommonCauses(blankToNull(request.commonCauses()));
        error.setExplanation(request.explanation().trim());
        error.setSolutionSteps(request.solutionSteps().trim());
        error.setCorrectedCode(request.correctedCode() == null || request.correctedCode().isBlank()
                ? null : request.correctedCode().stripTrailing());
        error.setLanguage(language);
        error.setCategory(category);
        error.getRelatedErrors().clear();
        error.getRelatedErrors().addAll(related);
    }

    private static Sort toSort(String sort) {
        String key = sort == null ? "newest" : sort.toLowerCase(Locale.ROOT);
        return switch (key) {
            case "oldest" -> Sort.by(Sort.Order.asc("createdAt"), Sort.Order.asc("id"));
            case "title", "alpha", "az" -> Sort.by(Sort.Order.asc("title").ignoreCase(), Sort.Order.asc("id"));
            case "titledesc", "za" -> Sort.by(Sort.Order.desc("title").ignoreCase(), Sort.Order.desc("id"));
            case "popular" -> Sort.by(Sort.Order.desc("viewCount"), Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
            default -> Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
        };
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
