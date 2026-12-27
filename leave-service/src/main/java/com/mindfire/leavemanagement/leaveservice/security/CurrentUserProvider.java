package com.mindfire.leavemanagement.leaveservice.security;

import com.mindfire.leavemanagement.leaveservice.enums.Role;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component
public class CurrentUserProvider {

    public AuthenticatedUser getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            throw new AuthenticationCredentialsNotFoundException("No authenticated user");
        }
        return new AuthenticatedUser(
                Long.valueOf(jwt.getSubject()),
                Role.valueOf(jwt.getClaimAsString(JwtClaims.ROLE)),
                jwt.getClaimAsString(JwtClaims.TENANT));
    }
}
