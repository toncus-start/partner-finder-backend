package com.partnerfinder.service;

import com.partnerfinder.dto.PartnerDTO;
import com.partnerfinder.entity.Partner;
import com.partnerfinder.repository.FavouriteRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class FavouriteService {

    private final FavouriteRepository favouriteRepository;

    public FavouriteService(FavouriteRepository favouriteRepository) {
        this.favouriteRepository = favouriteRepository;
    }

    public List<PartnerDTO> list(String username) {
        return favouriteRepository.findPartners(username).stream().map(this::toDto).toList();
    }

    public List<Integer> ids(String username) {
        return favouriteRepository.findPrivateNos(username);
    }

    public void add(String username, int privateNo) {
        favouriteRepository.add(username, privateNo);
    }

    public void remove(String username, int privateNo) {
        favouriteRepository.remove(username, privateNo);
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