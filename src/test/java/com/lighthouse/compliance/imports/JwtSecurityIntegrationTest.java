package com.lighthouse.compliance.imports;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lighthouse.compliance.support.LocalJwt;
import com.lighthouse.compliance.support.LocalJwtConfig;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;

@Import(LocalJwtConfig.class)
@TestPropertySource(properties = "lighthouse.imports.scheduler.enabled=false")
class JwtSecurityIntegrationTest extends AbstractImportIntegrationTest {

    private ResultActions getWithBearer(String token) throws Exception {
        return mockMvc.perform(get(IMPORTS).header("Authorization", "Bearer " + token));
    }

    private void assertUnauthorized(ResultActions result) throws Exception {
        result.andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
    }

    private void assertForbidden(ResultActions result) throws Exception {
        result.andExpect(status().isForbidden()).andExpect(content().contentTypeCompatibleWith("application/problem+json"));
    }

    @Test
    void singleTrainingRoleBecomesTheTrainingAuthority() throws Exception {
        getWithBearer(LocalJwt.token("training-1", "training")).andExpect(status().isOk());
    }

    @Test
    void realmRolesOutsideTheApplicationAreIgnored() throws Exception {
        getWithBearer(LocalJwt.token("training-1", "training", "offline_access", "default-roles-lighthouse"))
                .andExpect(status().isOk());
    }

    @Test
    void twoApplicationRolesAreForbidden() throws Exception {
        assertForbidden(getWithBearer(LocalJwt.token("training-1", "training", "manager")));
    }

    @Test
    void adminIsExclusiveAndCannotAccessTrainingImports() throws Exception {
        String quality = "/api/compliance/ai-quality/runs/latest";
        assertForbidden(getWithBearer(LocalJwt.token("operator", "admin")));
        for (String token : java.util.List.of(LocalJwt.token("training-1", "training"),
                LocalJwt.token("operator", "admin", "training"))) {
            assertForbidden(mockMvc.perform(get(quality).header("Authorization", "Bearer " + token)));
        }
        mockMvc.perform(get(quality).header("Authorization", "Bearer " + LocalJwt.token("operator", "admin")))
                .andExpect(status().isNotFound());
    }

    @Test
    void noApplicationRoleIsForbidden() throws Exception {
        assertForbidden(getWithBearer(LocalJwt.token("nobody-1", "offline_access")));
        assertForbidden(getWithBearer(LocalJwt.token("nobody-1")));
        assertForbidden(getWithBearer(LocalJwt.tokenWithoutRealmAccess("nobody-1")));
    }

    @Test
    void managerIsForbidden() throws Exception {
        assertForbidden(getWithBearer(LocalJwt.token("manager-1", "manager")));
    }

    @Test
    void malformedTokenIsUnauthorized() throws Exception {
        assertUnauthorized(getWithBearer("not-a-jwt"));
    }

    @Test
    void tokenSignedByAnotherKeyIsUnauthorized() throws Exception {
        assertUnauthorized(getWithBearer(LocalJwt.tokenSignedByAnotherKey("training-1", "training")));
    }

    @Test
    void expiredTokenIsUnauthorized() throws Exception {
        assertUnauthorized(getWithBearer(LocalJwt.expiredToken("training-1", "training")));
    }

    @Test
    void tokenForAnotherAudienceIsUnauthorized() throws Exception {
        assertUnauthorized(getWithBearer(LocalJwt.tokenForAnotherAudience("training-1", "training")));
    }
}
