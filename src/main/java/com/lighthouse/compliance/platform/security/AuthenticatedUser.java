package com.lighthouse.compliance.platform.security;

public record AuthenticatedUser(String subject, String username, String email, LighthouseRole role) {
}
