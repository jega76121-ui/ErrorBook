package com.errorbook.controller;

import com.errorbook.dto.ErrorDetailDto;
import com.errorbook.dto.ErrorRequest;
import com.errorbook.dto.ErrorSummaryDto;
import com.errorbook.dto.PageResponse;
import com.errorbook.service.ErrorService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/errors")
public class ErrorController {

    private final ErrorService errorService;

    public ErrorController(ErrorService errorService) {
        this.errorService = errorService;
    }

    /** List with optional search text (q), language/category filters, sorting and pagination. */
    @GetMapping
    public PageResponse<ErrorSummaryDto> list(@RequestParam(required = false) String q,
                                              @RequestParam(required = false) Long languageId,
                                              @RequestParam(required = false) Long categoryId,
                                              @RequestParam(defaultValue = "newest") String sort,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "9") int size) {
        return errorService.search(q, languageId, categoryId, sort, page, size);
    }

    /** Same filters as the list; defaults to a short page and is used for live search suggestions. */
    @GetMapping("/search")
    public PageResponse<ErrorSummaryDto> search(@RequestParam(required = false) String q,
                                                @RequestParam(required = false) Long languageId,
                                                @RequestParam(required = false) Long categoryId,
                                                @RequestParam(defaultValue = "newest") String sort,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "8") int size) {
        return errorService.search(q, languageId, categoryId, sort, page, size);
    }

    @GetMapping("/{id}")
    public ErrorDetailDto get(@PathVariable Long id, @RequestParam(defaultValue = "true") boolean track) {
        return errorService.getById(id, track);
    }

    @PostMapping
    public ResponseEntity<ErrorDetailDto> create(@Valid @RequestBody ErrorRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(errorService.create(request));
    }

    @PutMapping("/{id}")
    public ErrorDetailDto update(@PathVariable Long id, @Valid @RequestBody ErrorRequest request) {
        return errorService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        errorService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
