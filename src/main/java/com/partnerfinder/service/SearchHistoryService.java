package com.partnerfinder.service;

import com.partnerfinder.dto.SearchHistoryDTO;
import com.partnerfinder.entity.SearchHistory;
import com.partnerfinder.repository.SearchHistoryRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class SearchHistoryService {

    private final SearchHistoryRepository historyRepository;

    public SearchHistoryService(SearchHistoryRepository historyRepository) {
        this.historyRepository = historyRepository;
    }

    /**
     * Records a search for a user. Any older entry with the same
     * (query, mode) is removed first, so the newest one wins.
     */
    public SearchHistoryDTO save(String username, String query, String mode, int resultCount) {
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("query must not be blank");
        }
        String cleanQuery = query.trim();
        String cleanMode = (mode == null || mode.isBlank())
                ? "PATTERN"
                : mode.trim().toUpperCase();

        historyRepository.deleteDuplicates(username, cleanQuery, cleanMode);

        SearchHistory history = new SearchHistory(
                null,
                username,
                cleanQuery,
                cleanMode,
                resultCount,
                LocalDateTime.now());
        SearchHistory saved = historyRepository.insert(history);
        return toDto(saved);
    }

    public List<SearchHistoryDTO> list(String username) {
        return historyRepository.findByUsername(username)
                .stream()
                .map(this::toDto)
                .toList();
    }

    public void clear(String username) {
        historyRepository.deleteByUsername(username);
    }

    public void deleteOne(String username, Long id) {
        historyRepository.deleteOne(username, id);
    }

    private SearchHistoryDTO toDto(SearchHistory h) {
        return new SearchHistoryDTO(
                h.getId(),
                h.getQuery(),
                h.getSearchMode(),
                h.getResultCount(),
                h.getSearchedAt());
    }
}