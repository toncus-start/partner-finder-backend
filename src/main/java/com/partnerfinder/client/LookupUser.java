package com.partnerfinder.client;

/**
 * A user returned by OpenTalk's {@code /v1/users/lookup} endpoint.
 * Field names mirror the API response so parsing stays a simple map read.
 */
public record LookupUser(
        String uid,
        String displayName,
        String shareCode,
        String userNumber,
        Boolean isFollowing
) {
}
