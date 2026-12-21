package com.resourcestorage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.resourcestorage.exception.ApiErrors;
import com.resourcestorage.exception.ApiException;
import com.resourcestorage.features.projectkey.controller.ProjectKeyController;
import com.resourcestorage.features.projectkey.dto.request.ProjectKeyRequest;
import com.resourcestorage.features.projectkey.dto.request.ProjectKeyUpdateRequest;
import com.resourcestorage.features.projectkey.dto.response.ProjectKey;
import com.resourcestorage.features.projectkey.mapper.ProjectKeyMapper;
import com.resourcestorage.features.projectkey.model.ProjectKeyEntity;
import com.resourcestorage.features.projectkey.repository.ProjectKeyRepository;
import com.resourcestorage.features.projectkey.service.impl.ProjectKeyServiceImpl;
import com.resourcestorage.shared.component.ProjectKeyGenerator;
import com.resourcestorage.shared.constant.MediaNames;
import com.resourcestorage.shared.domain.StringTrimEntityListener;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mapstruct.factory.Mappers;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.lang.reflect.Proxy;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

class ProjectKeyTest {
    private final ProjectKeyMapper mapper = Mappers.getMapper(ProjectKeyMapper.class);
    private final ObjectMapper json = new ObjectMapper().findAndRegisterModules();
    private final ProjectKeyGenerator keyGenerator = new ProjectKeyGenerator();

    @ParameterizedTest
    @CsvSource({
        "my-app, my-app",
        "A, a",
        "'  My   App & Studio!  ', my-app-studio",
        "MEDIA PORTAL, media-portal",
        "Café Déjà Vu, cafe-deja-vu",
        "123 Movies, p-123-movies",
        "映画, project",
        "映画 2026, p-2026",
        "' ... ! ', project",
        "'', project",
        "Images, p-images",
        "photos, p-photos",
        "Metadata, p-metadata",
        "Videos, p-videos",
        "İmages!, p-images",
        "abcdefghijklmnopqrstuvwxyz0123456789, abcdefghijklmnopqrstuvwxyz012345",
        "abcdefghijklmnopqrstuvwxyz01234 next, abcdefghijklmnopqrstuvwxyz01234",
        "1234567890123456789012345678901234567890, p-123456789012345678901234567890"
    })
    void generatesValidProjectCodes(String name, String expectedCode) {
        String code = keyGenerator.generateCode(name);

        assertEquals(expectedCode, code);
        assertTrue(code.matches(MediaNames.PROJECT_CODE));
        assertFalse(MediaNames.reservedProjectCode(code));
    }

    @Test
    void createsProjectWithCodeDerivedFromName() throws Exception {
        var repository =
                (ProjectKeyRepository)
                        Proxy.newProxyInstance(
                                ProjectKeyRepository.class.getClassLoader(),
                                new Class<?>[] {ProjectKeyRepository.class},
                                (proxy, method, args) -> {
                                    assertEquals("saveAndFlush", method.getName());
                                    var project = (ProjectKeyEntity) args[0];
                                    assertEquals("p-images", project.getCode());
                                    ReflectionTestUtils.invokeMethod(project, "prePersist");
                                    return project;
                                });
        var service = new ProjectKeyServiceImpl(repository, mapper, keyGenerator);
        var mvc =
                MockMvcBuilders.standaloneSetup(new ProjectKeyController(service))
                        .setControllerAdvice(new ApiErrors())
                        .build();

        var response =
                mvc.perform(
                                post("/api/v1/admin/media/projects")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(
                                                """
                                                {"name":"Images"}
                                                """))
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse();

        var project = json.readTree(response.getContentAsString()).get("data");
        assertEquals("Images", project.get("name").asText());
        assertEquals("p-images", project.get("code").asText());
        assertTrue(project.get("projectKey").asText().startsWith("sm_pk_"));
    }

    @Test
    void generatesDistinctUrlSafeProjectKeys() {
        var generator = new ProjectKeyGenerator();
        var key = generator.generate();

        assertTrue(key.matches("sm_pk_[A-Za-z0-9_-]{43}"));
        assertEquals(32, Base64.getUrlDecoder().decode(key.substring("sm_pk_".length())).length);
        assertNotEquals(key, generator.generate());
    }

    @Test
    void validatesBothUtf16LengthAndCodePointCount() {
        var generator = new ProjectKeyGenerator();

        assertFalse(generator.isValidLength(null));
        assertFalse(generator.isValidLength("a".repeat(31)));
        assertTrue(generator.isValidLength("a".repeat(32)));
        assertTrue(generator.isValidLength("a".repeat(255)));
        assertFalse(generator.isValidLength("a".repeat(256)));
        assertTrue(generator.isValidLength("a".repeat(254) + "😀"));
        assertFalse(generator.isValidLength("a".repeat(253) + "😀😀"));
    }

    @Test
    void mapsTheStoredKeyToJsonAndKeepsItOutOfToString() throws Exception {
        var project = testProject();
        var key = "issued-test-credential";
        project.setProjectKey(key);

        assertTrue(project.isNew());
        assertNull(project.getId());
        assertNull(project.getCreatedAt());
        ReflectionTestUtils.invokeMethod(project, "prePersist");
        assertNotNull(project.getId());
        assertNotNull(project.getCreatedAt());
        ReflectionTestUtils.invokeMethod(project, "markPersisted");
        assertFalse(project.isNew());

        var response = mapper.toResponse(project);
        var body = json.valueToTree(response);

        assertEquals(6, body.size());
        assertEquals(project.getId().toString(), body.get("id").asText());
        assertEquals(project.getCode(), body.get("code").asText());
        assertEquals("Test Project", body.get("name").asText());
        assertEquals("ACTIVE", body.get("status").asText());
        assertEquals(key, body.get("projectKey").asText());
        assertEquals(json.valueToTree(project.getCreatedAt()), body.get("createdAt"));
        assertFalse(response.toString().contains(key));
        assertEquals(response, json.treeToValue(body, ProjectKey.class));
        assertEquals(List.of(response), mapper.toResponses(List.of(project)));
    }

    @Test
    void updatesTheNameWithoutTrimmingTheKey() {
        var project = testProject();
        var key = "  exact credential  ";
        project.setProjectKey(key);
        project.setStatus("INACTIVE");
        ReflectionTestUtils.invokeMethod(project, "prePersist");
        ReflectionTestUtils.invokeMethod(project, "markPersisted");
        var id = project.getId();
        var createdAt = project.getCreatedAt();

        mapper.updateEntity(new ProjectKeyUpdateRequest(" Renamed Project ", null, null), project);
        new StringTrimEntityListener().trimStringFields(project);

        assertEquals(id, project.getId());
        assertEquals(createdAt, project.getCreatedAt());
        assertFalse(project.isNew());
        assertEquals("test-project", project.getCode());
        assertEquals("Renamed Project", mapper.toResponse(project).getName());
        assertEquals(key, mapper.toResponse(project).getProjectKey());
        assertEquals("INACTIVE", project.getStatus());
    }

    @Test
    void revokesCredentialsIndependentlyOfSoftDeletion() {
        var project = testProject();
        project.setProjectKey("first-key");
        project.setProjectKey(null);

        assertFalse(project.getIsDeleted());
        assertNull(project.getProjectKey());
        assertFalse(json.valueToTree(mapper.toResponse(project)).has("projectKey"));

        var key = "second-key";
        project.setProjectKey(key);
        project.setIsDeleted(true);

        assertTrue(project.getIsDeleted());
        assertEquals(key, project.getProjectKey());
        assertEquals(key, json.valueToTree(mapper.toResponse(project)).get("projectKey").asText());
    }

    @Test
    void softDeletesProjectById() {
        var project = testProject();
        var service = serviceFor(project, "findById");
        var id = project.getId();

        assertFalse(project.getIsDeleted());
        assertEquals(mapper.toResponse(project), service.delete(id));
        assertTrue(project.getIsDeleted());

        var error = assertThrows(ApiException.class, () -> service.delete(id));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        assertEquals("Media project not found", error.getReason());
    }

    @Test
    void renamesWithoutChangingTheKey() throws Exception {
        var project = testProject();

        update(
                        project,
                        """
                        {"name":"Renamed Project"}
                        """)
                .andExpect(status().isOk());

        assertEquals("Renamed Project", project.getName());
        assertEquals("issued-key", project.getProjectKey());
    }

    @Test
    void regeneratesTheKeyWithoutChangingTheName() throws Exception {
        var project = testProject();

        update(
                        project,
                        """
                        {"regenerateKey":true}
                        """)
                .andExpect(status().isOk());

        assertEquals("Test Project", project.getName());
        assertTrue(project.getProjectKey().startsWith("sm_pk_"));
    }

    @Test
    void updatesStatusWithoutChangingTheNameOrKey() throws Exception {
        var project = testProject();

        update(
                        project,
                        """
                        {"status":"inactive"}
                        """)
                .andExpect(status().isOk());

        assertEquals("Test Project", project.getName());
        assertEquals("INACTIVE", project.getStatus());
        assertEquals("issued-key", project.getProjectKey());
        assertFalse(project.getIsDeleted());

        update(
                        project,
                        """
                        {"status":"ACTIVE"}
                        """)
                .andExpect(status().isOk());

        assertEquals("ACTIVE", project.getStatus());
    }

    @Test
    void rejectsBlankName() throws Exception {
        var project = testProject();

        update(
                        project,
                        """
                        {"name":"  \\t\\n"}
                        """)
                .andExpect(status().isBadRequest());

        assertEquals("Test Project", project.getName());
    }

    @Test
    void rejectsInvalidStatus() throws Exception {
        var project = testProject();

        update(
                        project,
                        """
                        {"status":"ARCHIVED"}
                        """)
                .andExpect(status().isBadRequest());

        assertEquals("ACTIVE", project.getStatus());
    }

    private ResultActions update(ProjectKeyEntity project, String body) throws Exception {
        var service = serviceFor(project, "findForUpdate");
        var mvc = MockMvcBuilders.standaloneSetup(new ProjectKeyController(service)).build();
        return mvc.perform(
                put("/api/v1/admin/media/projects/{id}", project.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body));
    }

    private ProjectKeyServiceImpl serviceFor(ProjectKeyEntity project, String lookupMethod) {
        ReflectionTestUtils.invokeMethod(project, "prePersist");
        var repository =
                (ProjectKeyRepository)
                        Proxy.newProxyInstance(
                                ProjectKeyRepository.class.getClassLoader(),
                                new Class<?>[] {ProjectKeyRepository.class},
                                (proxy, method, args) -> {
                                    if (!method.getName().equals(lookupMethod)) {
                                        throw new UnsupportedOperationException(method.getName());
                                    }
                                    return project.getId().equals(args[0])
                                            ? Optional.of(project)
                                            : Optional.empty();
                                });
        return new ProjectKeyServiceImpl(repository, mapper, new ProjectKeyGenerator());
    }

    private ProjectKeyEntity testProject() {
        return mapper.toEntity(new ProjectKeyRequest("Test Project"), "test-project", "issued-key");
    }
}
