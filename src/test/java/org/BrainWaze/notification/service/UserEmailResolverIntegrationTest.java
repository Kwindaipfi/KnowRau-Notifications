package org.BrainWaze.notification.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class UserEmailResolverIntegrationTest {

    @Autowired
    private UserEmailResolver userEmailResolver;

    @Test
    void shouldResolveUserEmailFromUserService() {

        Long userId = 89L;

        String email = userEmailResolver.resolveEmail(userId);

        assertNotNull(email);
        assertFalse(email.isBlank());

        System.out.println(
                "Successfully resolved email: " + email
        );
    }
}