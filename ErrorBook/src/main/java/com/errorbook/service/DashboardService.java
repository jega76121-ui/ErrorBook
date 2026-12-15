package com.errorbook.service;

import com.errorbook.dto.NameCountDto;
import com.errorbook.dto.StatisticsDto;
import com.errorbook.repository.CategoryRepository;
import com.errorbook.repository.ErrorRepository;
import com.errorbook.repository.LanguageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DashboardService {

    private final ErrorRepository errorRepository;
    private final LanguageRepository languageRepository;
    private final CategoryRepository categoryRepository;
    private final ErrorService errorService;

    public DashboardService(ErrorRepository errorRepository, LanguageRepository languageRepository,
                            CategoryRepository categoryRepository, ErrorService errorService) {
        this.errorRepository = errorRepository;
        this.languageRepository = languageRepository;
        this.categoryRepository = categoryRepository;
        this.errorService = errorService;
    }

    @Transactional
    public StatisticsDto getStatistics() {
        List<NameCountDto> byLanguage = languageRepository.findAllByOrderByNameAsc().stream()
                .map(l -> new NameCountDto(l.getId(), l.getName(), l.getColor(), null, errorRepository.countByLanguageId(l.getId())))
                .toList();
        List<NameCountDto> byCategory = categoryRepository.findAllByOrderByNameAsc().stream()
                .map(c -> new NameCountDto(c.getId(), c.getName(), null, c.getIcon(), errorRepository.countByCategoryId(c.getId())))
                .toList();
        return new StatisticsDto(
                errorRepository.count(),
                languageRepository.count(),
                categoryRepository.count(),
                errorRepository.sumViewCount(),
                byLanguage,
                byCategory,
                errorService.search(null, null, null, "popular", 0, 5).content(),
                errorService.search(null, null, null, "newest", 0, 5).content());
    }
}
