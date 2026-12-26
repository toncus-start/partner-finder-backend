package com.partnerfinder.dto;

import java.time.LocalDateTime;

/**
 * JSON shape returned by GET /api/partners/search. Example:

 */
public record PartnerDTO(
        Integer privateNo,
        String name,
        String gender,
        String uid,
        String email,
        String country,
        String state,
        String androidId,
        LocalDateTime nextBillingDate
) {
}