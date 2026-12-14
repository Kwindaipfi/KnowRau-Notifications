package org.BrainWaze.notification.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.BrainWaze.notification.dto.UserEmailResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserEmailResolver {

    private final RestClient userServiceRestClient;

    public String resolveEmail(Long userId) {

        if (userId == null) {
            throw new IllegalArgumentException("User ID cannot be null");
        }

        try {

            UserEmailResponse response = userServiceRestClient.get()
                    .uri("/brainWaze/User/{userId}", userId)
                    .retrieve().onStatus(HttpStatusCode::is4xxClientError,
                            (request, result) -> {
                                throw new IllegalStateException("User Service rejected lookup for user " + userId + ": " + result.getStatusCode());}
                    ).body(UserEmailResponse.class);

            if (response == null || response.email() == null || response.email().isBlank()) {
                throw new IllegalStateException("No email address found for user " + userId);
            }
            return response.email();

        } catch (RestClientException ex) {
            log.error("Unable to retrieve email address for user {}", userId, ex);
            throw new IllegalStateException("User email lookup failed for user " + userId, ex);
        }
    }
}