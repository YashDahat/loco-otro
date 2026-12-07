package com.webappfoundation.site.common;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Set;

/**
 * Role gate for the /api/v1/staff/** read endpoints (booking sheets for the HOST/KITCHEN board users).
 * SecurityConfig leaves these paths open, so each call checks STAFF / ADMIN / SUPER_ADMIN itself.
 */
public final class StaffAccess {

    private static final Set<String> ALLOWED = Set.of("STAFF", "ADMIN", "SUPER_ADMIN");

    private StaffAccess() {
    }

    public static void requireStaff() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to continue");
        }
        boolean ok = false;
        for (GrantedAuthority g : auth.getAuthorities()) {
            if (ALLOWED.contains(g.getAuthority())) {
                ok = true;
                break;
            }
        }
        if (!ok) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Staff only");
        }
    }
}
