package com.errorbook.service;

import com.errorbook.dto.LanguageDto;
import com.errorbook.dto.LanguageRequest;
import com.errorbook.entity.ProgrammingLanguage;
import com.errorbook.exception.ConflictException;
import com.errorbook.exception.DuplicateResourceException;
import com.errorbook.exception.ResourceNotFoundException;
import com.errorbook.repository.ErrorRepository;
import com.errorbook.repository.LanguageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class LanguageService {

    private static final String DEFAULT_COLOR = "#6c757d";

    private final LanguageRepository languageRepository;
    private final ErrorRepository errorRepository;

    public LanguageService(LanguageRepository languageRepository, ErrorRepository errorRepository) {
        this.languageRepository = languageRepository;
        this.errorRepository = errorRepository;
    }

    @Transactional
    public List<LanguageDto> findAll() {
        return languageRepository.findAllByOrderByNameAsc().stream().map(this::toDto).toList();
    }

    @Transactional
    public LanguageDto findById(Long id) {
        return toDto(load(id));
    }

    @Transactional
    public LanguageDto create(LanguageRequest request) {
        String name = request.name().trim();
        if (languageRepository.findByNameIgnoreCase(name).isPresent()) {
            throw new DuplicateResourceException("A language named '" + name + "' already exists.");
        }
        ProgrammingLanguage language = new ProgrammingLanguage();
        apply(language, request, name);
        return toDto(languageRepository.save(language));
    }

    @Transactional
    public LanguageDto update(Long id, LanguageRequest request) {
        ProgrammingLanguage language = load(id);
        String name = request.name().trim();
        Optional<ProgrammingLanguage> same = languageRepository.findByNameIgnoreCase(name);
        if (same.isPresent() && !same.get().getId().equals(id)) {
            throw new DuplicateResourceException("A language named '" + name + "' already exists.");
        }
        apply(language, request, name);
        return toDto(languageRepository.saveAndFlush(language));
    }

    @Transactional
    public void delete(Long id) {
        ProgrammingLanguage language = load(id);
        long used = errorRepository.countByLanguageId(id);
        if (used > 0) {
            throw new ConflictException("Cannot delete '" + language.getName() + "': " + used
                    + " error(s) still use it. Move or delete those errors first.");
        }
        languageRepository.delete(language);
    }

    private ProgrammingLanguage load(Long id) {
        return languageRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Language " + id + " was not found."));
    }

    private void apply(ProgrammingLanguage language, LanguageRequest request, String name) {
        language.setName(name);
        language.setDescription(blankToNull(request.description()));
        language.setColor(request.color() == null || request.color().isBlank() ? DEFAULT_COLOR : request.color().toLowerCase());
        language.setHighlightAlias(blankToNull(request.highlightAlias()));
    }

    private LanguageDto toDto(ProgrammingLanguage l) {
        return new LanguageDto(l.getId(), l.getName(), l.getDescription(), l.getColor(), l.getHighlightAlias(),
                errorRepository.countByLanguageId(l.getId()));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
