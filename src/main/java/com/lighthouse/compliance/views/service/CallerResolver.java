package com.lighthouse.compliance.views.service;

import com.lighthouse.compliance.calculation.domain.EmailAddress;
import com.lighthouse.compliance.calculation.entity.Person;
import com.lighthouse.compliance.calculation.repository.PersonRepository;
import com.lighthouse.compliance.platform.security.AuthenticatedUser;
import com.lighthouse.compliance.platform.security.CurrentUser;
import com.lighthouse.compliance.platform.web.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CallerResolver {

    private final CurrentUser currentUser;
    private final PersonRepository people;

    public Caller resolve() {
        AuthenticatedUser user = currentUser.require();
        Person person = people.findByEmailKey(EmailAddress.normalize(user.email()))
                .orElseThrow(() -> ApiException.notFound("No person matches the signed-in user."));
        return new Caller(user, person.getId());
    }
}
