package com.lighthouse.compliance.platform.audit;

import com.lighthouse.compliance.platform.security.AuthenticatedUser;

record AuditActor(String subject, String username, String role) {

    static final AuditActor SYSTEM = new AuditActor("system", "compliance", "SYSTEM");

    static AuditActor of(AuthenticatedUser user) {
        return new AuditActor(user.subject(), user.username(), user.role().name());
    }
}
