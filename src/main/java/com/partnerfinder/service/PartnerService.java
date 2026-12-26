package com.partnerfinder.service;

import com.partnerfinder.dto.PageResponse;
import com.partnerfinder.dto.PartnerDTO;
import com.partnerfinder.entity.GenderFilter;
import com.partnerfinder.entity.Partner;
import com.partnerfinder.entity.SearchBy;
import com.partnerfinder.entity.SearchMode;
import com.partnerfinder.repository.PartnerRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PartnerService {

    private static final int MAX_PAGE_SIZE = 100;

    private final PartnerRepository partnerRepository;

    public PartnerService(PartnerRepository partnerRepository) {
        this.partnerRepository = partnerRepository;
    }

    public PageResponse<PartnerDTO> search(String query,
                                           SearchMode mode,
                                           SearchBy searchBy,
                                           GenderFilter gender,
                                           String country,
                                           String state,
                                           Integer minAge,
                                           Integer maxAge,
                                           String interests,
                                           int page,
                                           int size) {

        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        int safePage = Math.max(page, 0);

        List<Partner> rows = partnerRepository.search(
                query, mode, searchBy, gender, country, state, minAge, maxAge, interests, safePage, safeSize);
        long total = partnerRepository.count(query, mode, searchBy, gender, country, state, minAge, maxAge, interests);

        int totalPages = (total == 0) ? 0 : (int) Math.ceil((double) total / safeSize);
        boolean hasNext = (safePage + 1) < totalPages;

        List<PartnerDTO> content = rows.stream().map(this::toDto).toList();
        return new PageResponse<>(content, safePage, safeSize, total, totalPages, hasNext);
    }

    public List<String> findDistinctCountries() {
        return partnerRepository.findDistinctCountries();
    }

    public List<String> findDistinctStates(String country) {
        if (country == null || country.isBlank()) {
            return List.of();
        }
        return partnerRepository.findDistinctStates(country.trim());
    }

    public List<String> findDistinctInterests() {
        return partnerRepository.findDistinctInterests();
    }

    public List<Integer> findDistinctAges() {
        return partnerRepository.findDistinctAges();
    }

    private PartnerDTO toDto(Partner p) {
        return new PartnerDTO(
                p.getPrivateNo(),
                p.getName(),
                p.getGender(),
                p.getUid(),
                p.getEmail(),
                p.getCountry(),
                p.getState(),
                p.getAndroidId(),
                p.getNextBillingDate(),
                p.getAge(),
                p.getInterests(),
                p.getSearchNames(),
                p.getPhotoUrl());
    }
}