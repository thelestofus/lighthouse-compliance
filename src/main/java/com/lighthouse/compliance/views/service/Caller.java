package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.platform.security.AuthenticatedUser;
import java.util.UUID;

public record Caller(AuthenticatedUser user, UUID personId) {
}
