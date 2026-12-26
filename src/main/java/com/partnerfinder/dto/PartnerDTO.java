package com.partnerfinder.dto;

import java.time.LocalDateTime;

/**
 * JSON shape returned by GET /api/partners/search.
 *
 * <p>All fields are optional on the wire (a partner row may have a null age or
 * no interests). {@code age} and {@code interests} are populated from the
 * advanced-search columns added by the feature branch.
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
        LocalDateTime nextBillingDate,
        Integer age,
        String interests,
        String searchNames,
        String photoUrl
) {
}