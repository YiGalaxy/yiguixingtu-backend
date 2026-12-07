package cn.yiguixingtu;

import cn.yiguixingtu.auth.mapper.AdminUserMapper;
import cn.yiguixingtu.auth.service.AdminBootstrapRunner;
import cn.yiguixingtu.content.entity.Category;
import cn.yiguixingtu.content.entity.Tag;
import cn.yiguixingtu.content.mapper.CategoryMapper;
import cn.yiguixingtu.content.mapper.TagMapper;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.session.MapSessionRepository;
import org.springframework.session.Session;
import org.springframework.test.context.ActiveProfiles;
import javax.imageio.ImageIO;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "springdoc.api-docs.enabled=true",
        "springdoc.swagger-ui.enabled=true",
        "ADMIN_BOOTSTRAP_USERNAME=testadmin",
        "ADMIN_BOOTSTRAP_PASSWORD=Test-only-Admin-Password-7f2a",
        "ADMIN_BOOTSTRAP_DISPLAY_NAME=测试管理员"
})
@AutoConfigureTestRestTemplate
@ActiveProfiles("test")
@Import(ApplicationContextTest.TestSessionConfiguration.class)
class ApplicationContextTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private Environment environment;

    @Autowired
    private CategoryMapper categoryMapper;

    @Autowired
    private TagMapper tagMapper;

    @TestConfiguration(proxyBeanMethods = false)
    static class TestSessionConfiguration {

        @Bean
        MapSessionRepository testSessionRepository() {
            return new MapSessionRepository(new ConcurrentHashMap<String, Session>());
        }
    }

    @Test
    void applicationContextStarts() {
        assertNotNull(environment.getProperty("spring.application.name"));
    }

    @Test
    void openApiDocumentIsAvailableWhenEnabled() {
        ResponseEntity<String> response = restTemplate.getForEntity("/v3/api-docs", String.class);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(com.jayway.jsonpath.JsonPath.read(response.getBody(), "$.openapi").toString().startsWith("3."));
        assertEquals("getCsrfToken",
                com.jayway.jsonpath.JsonPath.read(response.getBody(), "$.paths['/api/admin/auth/csrf'].get.operationId"));
        ResponseEntity<String> swaggerUi = restTemplate.getForEntity("/swagger-ui/index.html", String.class);
        assertEquals(HttpStatus.OK, swaggerUi.getStatusCode());
        assertTrue(swaggerUi.getHeaders().getContentType().toString().contains("text/html"));
        ResponseEntity<String> swaggerConfig = restTemplate.getForEntity("/v3/api-docs/swagger-config", String.class);
        assertEquals(HttpStatus.OK, swaggerConfig.getStatusCode());
        assertTrue(swaggerConfig.getHeaders().getContentType().toString().contains("json"));
    }

    @Test
    void csrfBootstrapReturnsReadableCookieAndHeaderToken() {
        ResponseEntity<String> response = restTemplate.getForEntity("/api/admin/auth/csrf", String.class);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("X-XSRF-TOKEN",
                com.jayway.jsonpath.JsonPath.read(response.getBody(), "$.data.headerName"));
        assertNotNull(com.jayway.jsonpath.JsonPath.read(response.getBody(), "$.data.token"));
        assertNotNull(cookieValue(response, "XSRF-TOKEN"));
    }

    @Test
    void loginRequiresCsrfAndCreatesConfiguredHttpOnlySessionCookie() {
        ResponseEntity<String> csrfResponse = restTemplate.getForEntity("/api/admin/auth/csrf", String.class);
        String csrfToken = com.jayway.jsonpath.JsonPath.read(csrfResponse.getBody(), "$.data.token");
        String csrfCookie = cookieValue(csrfResponse, "XSRF-TOKEN");
        String requestBody = "{\"username\":\"testadmin\",\"password\":\"Test-only-Admin-Password-7f2a\"}";

        HttpHeaders missingCsrfHeaders = new HttpHeaders();
        missingCsrfHeaders.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> missingCsrf = restTemplate.exchange("/api/admin/auth/login", HttpMethod.POST,
                new HttpEntity<>(requestBody, missingCsrfHeaders), String.class);
        assertEquals(HttpStatus.FORBIDDEN, missingCsrf.getStatusCode());

        HttpHeaders loginHeaders = new HttpHeaders();
        loginHeaders.setContentType(MediaType.APPLICATION_JSON);
        loginHeaders.set("Cookie", csrfCookie);
        loginHeaders.set("X-XSRF-TOKEN", csrfToken);
        ResponseEntity<String> login = restTemplate.exchange("/api/admin/auth/login", HttpMethod.POST,
                new HttpEntity<>(requestBody, loginHeaders), String.class);
        assertEquals(HttpStatus.OK, login.getStatusCode());
        assertEquals("testadmin", com.jayway.jsonpath.JsonPath.read(login.getBody(), "$.data.username"));
        String sessionCookie = cookieValue(login, "YIGUI_SESSION");
        assertNotNull(sessionCookie);
        assertTrue(login.getHeaders().get(HttpHeaders.SET_COOKIE).stream()
                .anyMatch(header -> header.startsWith("YIGUI_SESSION=") && header.contains("HttpOnly") && header.contains("Max-Age=1209600")));

        HttpHeaders currentHeaders = new HttpHeaders();
        currentHeaders.set("Cookie", sessionCookie);
        ResponseEntity<String> current = restTemplate.exchange("/api/admin/auth/me", HttpMethod.GET,
                new HttpEntity<>(currentHeaders), String.class);
        assertEquals(HttpStatus.OK, current.getStatusCode());
        assertEquals("测试管理员", com.jayway.jsonpath.JsonPath.read(current.getBody(), "$.data.displayName"));
    }

    @Test
    void invalidCredentialsAreRejected() {
        ResponseEntity<String> csrfResponse = restTemplate.getForEntity("/api/admin/auth/csrf", String.class);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Cookie", cookieValue(csrfResponse, "XSRF-TOKEN"));
        headers.set("X-XSRF-TOKEN", com.jayway.jsonpath.JsonPath.read(csrfResponse.getBody(), "$.data.token"));
        ResponseEntity<String> response = restTemplate.exchange("/api/admin/auth/login", HttpMethod.POST,
                new HttpEntity<>("{\"username\":\"testadmin\",\"password\":\"wrong-password\"}", headers),
                String.class);
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("UNAUTHORIZED", com.jayway.jsonpath.JsonPath.read(response.getBody(), "$.code"));
    }

    @Test
    void protectedRouteRejectsAnonymousRequestWithJsonError() {
        ResponseEntity<String> response = restTemplate.getForEntity("/api/admin/auth/me", String.class);
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("UNAUTHORIZED", com.jayway.jsonpath.JsonPath.read(response.getBody(), "$.code"));
        assertNotNull(com.jayway.jsonpath.JsonPath.read(response.getBody(), "$.traceId"));
    }

    @Test
    void missingBootstrapCredentialsDoNotCreateAnAdministrator() {
        AdminUserMapper mapper = mock(AdminUserMapper.class);
        AdminBootstrapRunner runner = new AdminBootstrapRunner(
                new MockEnvironment(), mapper, new BCryptPasswordEncoder());
        runner.run(mock(ApplicationArguments.class));
        verifyNoInteractions(mapper);
    }

    @Test
    void taxonomyCrudRespectsPublicEnabledStateAndUniqueSlugs() {
        ResponseEntity<String> csrfResponse = restTemplate.getForEntity("/api/admin/auth/csrf", String.class);
        String csrfToken = com.jayway.jsonpath.JsonPath.read(csrfResponse.getBody(), "$.data.token");
        String csrfCookie = cookieValue(csrfResponse, "XSRF-TOKEN");
        HttpHeaders loginHeaders = jsonHeaders();
        loginHeaders.set("Cookie", csrfCookie);
        loginHeaders.set("X-XSRF-TOKEN", csrfToken);
        ResponseEntity<String> login = restTemplate.exchange("/api/admin/auth/login", HttpMethod.POST,
                new HttpEntity<>("{\"username\":\"testadmin\",\"password\":\"Test-only-Admin-Password-7f2a\"}", loginHeaders),
                String.class);
        assertEquals(HttpStatus.OK, login.getStatusCode());
        String sessionCookie = cookieValue(login, "YIGUI_SESSION");
        assertNotNull(sessionCookie, "successful login must set the documented session cookie");
        assertTrue(login.getHeaders().get(HttpHeaders.SET_COOKIE).stream()
                .anyMatch(header -> header.startsWith("YIGUI_SESSION=") && header.contains("HttpOnly") && header.contains("Max-Age=1209600")));

        HttpHeaders adminHeaders = jsonHeaders();
        adminHeaders.set("Cookie", sessionCookie + "; " + csrfCookie);
        adminHeaders.set("X-XSRF-TOKEN", csrfToken);
        ResponseEntity<String> created = restTemplate.exchange("/api/admin/categories", HttpMethod.POST,
                new HttpEntity<>("{\"name\":\"城市漫游\",\"slug\":\"city\",\"sortOrder\":2,\"enabled\":true}", adminHeaders),
                String.class);
        assertEquals(HttpStatus.CREATED, created.getStatusCode());
        Number categoryIdValue = com.jayway.jsonpath.JsonPath.read(created.getBody(), "$.data.id");
        long categoryId = categoryIdValue.longValue();
        ResponseEntity<String> createdEarlier = restTemplate.exchange("/api/admin/categories", HttpMethod.POST,
                new HttpEntity<>("{\"name\":\"阅读手记\",\"slug\":\"reading\",\"sortOrder\":1,\"enabled\":true}", adminHeaders),
                String.class);
        assertEquals(HttpStatus.CREATED, createdEarlier.getStatusCode());

        HttpHeaders readHeaders = new HttpHeaders();
        readHeaders.set("Cookie", sessionCookie);
        ResponseEntity<String> adminList = restTemplate.exchange("/api/admin/categories", HttpMethod.GET,
                new HttpEntity<>(readHeaders), String.class);
        assertEquals(HttpStatus.OK, adminList.getStatusCode());
        assertEquals(3, (int) com.jayway.jsonpath.JsonPath.read(adminList.getBody(), "$.data.length()"));

        ResponseEntity<String> publicList = restTemplate.getForEntity("/api/categories", String.class);
        assertEquals(3, (int) com.jayway.jsonpath.JsonPath.read(publicList.getBody(), "$.data.length()"));
        assertEquals("essay", com.jayway.jsonpath.JsonPath.read(publicList.getBody(), "$.data[0].slug"));
        assertEquals("reading", com.jayway.jsonpath.JsonPath.read(publicList.getBody(), "$.data[1].slug"));

        ResponseEntity<String> duplicate = restTemplate.exchange("/api/admin/categories", HttpMethod.POST,
                new HttpEntity<>("{\"name\":\"重复分类\",\"slug\":\"city\"}", adminHeaders), String.class);
        assertEquals(HttpStatus.CONFLICT, duplicate.getStatusCode());

        ResponseEntity<String> disabled = restTemplate.exchange("/api/admin/categories/" + categoryId, HttpMethod.PUT,
                new HttpEntity<>("{\"name\":\"城市漫游\",\"slug\":\"city\",\"sortOrder\":2,\"enabled\":false}", adminHeaders),
                String.class);
        assertEquals(HttpStatus.OK, disabled.getStatusCode());
        ResponseEntity<String> publicAfterDisable = restTemplate.getForEntity("/api/categories", String.class);
        assertEquals(2, (int) com.jayway.jsonpath.JsonPath.read(publicAfterDisable.getBody(), "$.data.length()"));
        assertEquals("reading", com.jayway.jsonpath.JsonPath.read(publicAfterDisable.getBody(), "$.data[1].slug"));

        ResponseEntity<String> createdTag = restTemplate.exchange("/api/admin/tags", HttpMethod.POST,
                new HttpEntity<>("{\"name\":\"杭州\",\"slug\":\"hangzhou\",\"description\":\"城市漫游记录\",\"sortOrder\":2,\"enabled\":false}", adminHeaders), String.class);
        assertEquals(HttpStatus.CREATED, createdTag.getStatusCode());
        assertEquals("城市漫游记录", com.jayway.jsonpath.JsonPath.read(createdTag.getBody(), "$.data.description"));
        assertEquals(2, (int) com.jayway.jsonpath.JsonPath.read(createdTag.getBody(), "$.data.sortOrder"));
        assertEquals(false, com.jayway.jsonpath.JsonPath.read(createdTag.getBody(), "$.data.enabled"));
        ResponseEntity<String> duplicateTag = restTemplate.exchange("/api/admin/tags", HttpMethod.POST,
                new HttpEntity<>("{\"name\":\"另一个杭州\",\"slug\":\"hangzhou\"}", adminHeaders), String.class);
        assertEquals(HttpStatus.CONFLICT, duplicateTag.getStatusCode());
        Number tagIdValue = com.jayway.jsonpath.JsonPath.read(createdTag.getBody(), "$.data.id");
        long tagId = tagIdValue.longValue();
        ResponseEntity<String> earlierTag = restTemplate.exchange("/api/admin/tags", HttpMethod.POST,
                new HttpEntity<>("{\"name\":\"较早标签\",\"slug\":\"earlier-tag\",\"sortOrder\":1,\"enabled\":true}", adminHeaders), String.class);
        assertEquals(HttpStatus.CREATED, earlierTag.getStatusCode());
        long earlierTagId = ((Number) com.jayway.jsonpath.JsonPath.read(earlierTag.getBody(), "$.data.id")).longValue();
        ResponseEntity<String> adminTags = restTemplate.exchange("/api/admin/tags", HttpMethod.GET,
                new HttpEntity<>(adminHeaders), String.class);
        assertEquals(earlierTagId, ((Number) com.jayway.jsonpath.JsonPath.read(adminTags.getBody(), "$.data[0].id")).longValue());
        assertEquals(tagId, ((Number) com.jayway.jsonpath.JsonPath.read(adminTags.getBody(), "$.data[1].id")).longValue());
        ResponseEntity<String> defaultTag = restTemplate.exchange("/api/admin/tags", HttpMethod.POST,
                new HttpEntity<>("{\"name\":\"默认标签\",\"slug\":\"default-tag\"}", adminHeaders), String.class);
        assertEquals(HttpStatus.CREATED, defaultTag.getStatusCode());
        assertEquals("", com.jayway.jsonpath.JsonPath.read(defaultTag.getBody(), "$.data.description"));
        assertEquals(0, (int) com.jayway.jsonpath.JsonPath.read(defaultTag.getBody(), "$.data.sortOrder"));
        assertEquals(true, com.jayway.jsonpath.JsonPath.read(defaultTag.getBody(), "$.data.enabled"));
        ResponseEntity<String> updatedTag = restTemplate.exchange("/api/admin/tags/" + tagId, HttpMethod.PUT,
                new HttpEntity<>("{\"name\":\"杭州周末\",\"slug\":\"hangzhou-weekend\",\"description\":\"周末城市漫步\",\"sortOrder\":0,\"enabled\":true}", adminHeaders), String.class);
        assertEquals("杭州周末", com.jayway.jsonpath.JsonPath.read(updatedTag.getBody(), "$.data.name"));
        assertEquals("周末城市漫步", com.jayway.jsonpath.JsonPath.read(updatedTag.getBody(), "$.data.description"));
        assertEquals(0, (int) com.jayway.jsonpath.JsonPath.read(updatedTag.getBody(), "$.data.sortOrder"));
        assertEquals(true, com.jayway.jsonpath.JsonPath.read(updatedTag.getBody(), "$.data.enabled"));
        ResponseEntity<String> deletedTag = restTemplate.exchange("/api/admin/tags/" + tagId, HttpMethod.DELETE,
                new HttpEntity<>(adminHeaders), String.class);
        assertEquals(HttpStatus.OK, deletedTag.getStatusCode());
        assertEquals(HttpStatus.OK, restTemplate.exchange("/api/admin/tags/" + earlierTagId, HttpMethod.DELETE,
                new HttpEntity<>(adminHeaders), String.class).getStatusCode());
        long defaultTagId = ((Number) com.jayway.jsonpath.JsonPath.read(defaultTag.getBody(), "$.data.id")).longValue();
        assertEquals(HttpStatus.OK, restTemplate.exchange("/api/admin/tags/" + defaultTagId, HttpMethod.DELETE,
                new HttpEntity<>(adminHeaders), String.class).getStatusCode());
        ResponseEntity<String> deletedCategory = restTemplate.exchange("/api/admin/categories/" + categoryId,
                HttpMethod.DELETE, new HttpEntity<>(adminHeaders), String.class);
        assertEquals(HttpStatus.OK, deletedCategory.getStatusCode());
    }

    @Test
    void postCrudPublicationFiltersPaginationAndRelationConstraints() throws java.io.IOException {
        ResponseEntity<String> csrfResponse = restTemplate.getForEntity("/api/admin/auth/csrf", String.class);
        String csrfToken = com.jayway.jsonpath.JsonPath.read(csrfResponse.getBody(), "$.data.token");
        String csrfCookie = cookieValue(csrfResponse, "XSRF-TOKEN");
        HttpHeaders loginHeaders = jsonHeaders();
        loginHeaders.set("Cookie", csrfCookie);
        loginHeaders.set("X-XSRF-TOKEN", csrfToken);
        ResponseEntity<String> login = restTemplate.exchange("/api/admin/auth/login", HttpMethod.POST,
                new HttpEntity<>("{\"username\":\"testadmin\",\"password\":\"Test-only-Admin-Password-7f2a\"}", loginHeaders),
                String.class);
        assertEquals(HttpStatus.OK, login.getStatusCode());
        HttpHeaders adminHeaders = jsonHeaders();
        adminHeaders.set("Cookie", cookieValue(login, "YIGUI_SESSION") + "; " + csrfCookie);
        adminHeaders.set("X-XSRF-TOKEN", csrfToken);

        Category category = new Category();
        category.setName("文章测试分类");
        category.setSlug("post-test-" + System.nanoTime());
        category.setEnabled(true);
        category.setSortOrder(0);
        category.setCreatedAt(java.time.Instant.now());
        category.setUpdatedAt(java.time.Instant.now());
        categoryMapper.insert(category);
        Tag tag = new Tag();
        tag.setName("文章测试标签");
        tag.setSlug("post-tag-" + System.nanoTime());
        tag.setDescription("仅后台使用的标签");
        tag.setSortOrder(5);
        tag.setEnabled(false);
        tag.setCreatedAt(java.time.Instant.now());
        tag.setUpdatedAt(java.time.Instant.now());
        tagMapper.insert(tag);
        Tag publicTag = new Tag();
        publicTag.setName("公开优先标签");
        publicTag.setSlug("public-post-tag-" + System.nanoTime());
        publicTag.setDescription("公开标签");
        publicTag.setSortOrder(1);
        publicTag.setEnabled(true);
        publicTag.setCreatedAt(java.time.Instant.now());
        publicTag.setUpdatedAt(java.time.Instant.now());
        tagMapper.insert(publicTag);
        byte[] png = java.util.Base64.getDecoder().decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+j2ioAAAAASUVORK5CYII=");
        MultipartBodyBuilder uploadForm = new MultipartBodyBuilder();
        uploadForm.part("file", new ByteArrayResource(png) {
            @Override public String getFilename() { return "cover.png"; }
        }).contentType(MediaType.IMAGE_PNG);
        uploadForm.part("alt", "封面图片");
        HttpHeaders uploadHeaders = new HttpHeaders();
        uploadHeaders.set("Cookie", adminHeaders.getFirst("Cookie"));
        uploadHeaders.set("X-XSRF-TOKEN", csrfToken);
        ResponseEntity<String> uploadedMedia = restTemplate.exchange("/api/admin/media", HttpMethod.POST,
                new HttpEntity<>(uploadForm.build(), uploadHeaders), String.class);
        assertEquals(HttpStatus.CREATED, uploadedMedia.getStatusCode());
        long mediaId = ((Number) com.jayway.jsonpath.JsonPath.read(uploadedMedia.getBody(), "$.data.id")).longValue();
        String uploadedUrl = (String) com.jayway.jsonpath.JsonPath.read(uploadedMedia.getBody(), "$.data.url");
        java.nio.file.Path storedFile = java.nio.file.Path.of("data/media", uploadedUrl.substring("/media/".length()));
        if (java.nio.file.Files.getFileAttributeView(storedFile, java.nio.file.attribute.PosixFileAttributeView.class) != null) {
            assertEquals(java.nio.file.attribute.PosixFilePermissions.fromString("rw-r--r--"),
                    java.nio.file.Files.getPosixFilePermissions(storedFile));
        }

        ByteArrayOutputStream jpegBytes = new ByteArrayOutputStream();
        assertTrue(ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "jpg", jpegBytes));
        MultipartBodyBuilder jpegForm = new MultipartBodyBuilder();
        jpegForm.part("file", new ByteArrayResource(jpegBytes.toByteArray()) {
            @Override public String getFilename() { return "portrait.jpg"; }
        }).contentType(MediaType.parseMediaType("image/pjpeg"));
        HttpHeaders jpegHeaders = new HttpHeaders();
        jpegHeaders.set("Cookie", adminHeaders.getFirst("Cookie"));
        jpegHeaders.set("X-XSRF-TOKEN", csrfToken);
        ResponseEntity<String> uploadedJpeg = restTemplate.exchange("/api/admin/media", HttpMethod.POST,
                new HttpEntity<>(jpegForm.build(), jpegHeaders), String.class);
        assertEquals(HttpStatus.CREATED, uploadedJpeg.getStatusCode(), uploadedJpeg.getBody());
        long jpegMediaId = ((Number) com.jayway.jsonpath.JsonPath.read(uploadedJpeg.getBody(), "$.data.id")).longValue();
        assertEquals("image/jpeg", com.jayway.jsonpath.JsonPath.read(uploadedJpeg.getBody(), "$.data.mimeType"));
        assertTrue(((String) com.jayway.jsonpath.JsonPath.read(uploadedJpeg.getBody(), "$.data.fileName")).endsWith(".jpg"));
        assertEquals(HttpStatus.OK, restTemplate.exchange("/api/admin/media/" + jpegMediaId,
                HttpMethod.DELETE, new HttpEntity<>(adminHeaders), String.class).getStatusCode());

        ByteArrayOutputStream gifBytes = new ByteArrayOutputStream();
        assertTrue(ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "gif", gifBytes));
        MultipartBodyBuilder mislabeledGifForm = new MultipartBodyBuilder();
        mislabeledGifForm.part("file", new ByteArrayResource(gifBytes.toByteArray()) {
            @Override public String getFilename() { return "qq-image.jpg"; }
        }).contentType(MediaType.IMAGE_JPEG);
        HttpHeaders mislabeledGifHeaders = new HttpHeaders();
        mislabeledGifHeaders.set("Cookie", adminHeaders.getFirst("Cookie"));
        mislabeledGifHeaders.set("X-XSRF-TOKEN", csrfToken);
        ResponseEntity<String> uploadedMislabeledGif = restTemplate.exchange("/api/admin/media", HttpMethod.POST,
                new HttpEntity<>(mislabeledGifForm.build(), mislabeledGifHeaders), String.class);
        assertEquals(HttpStatus.CREATED, uploadedMislabeledGif.getStatusCode(), uploadedMislabeledGif.getBody());
        long gifMediaId = ((Number) com.jayway.jsonpath.JsonPath.read(uploadedMislabeledGif.getBody(), "$.data.id")).longValue();
        assertEquals("image/gif", com.jayway.jsonpath.JsonPath.read(uploadedMislabeledGif.getBody(), "$.data.mimeType"));
        assertEquals("qq-image.gif", com.jayway.jsonpath.JsonPath.read(uploadedMislabeledGif.getBody(), "$.data.fileName"));
        assertEquals(HttpStatus.OK, restTemplate.exchange("/api/admin/media/" + gifMediaId,
                HttpMethod.DELETE, new HttpEntity<>(adminHeaders), String.class).getStatusCode());

        String body = "{\"title\":\"星途测试文章\",\"slug\":\"post-test-" + System.nanoTime()
                + "\",\"excerpt\":\"用于筛选的测试摘要\",\"bodyMarkdown\":\"# 正文\\n\\n内容足够可读\","
                + "\"status\":\"draft\",\"visibility\":\"public\",\"categoryId\":" + category.getId()
                + ",\"tagIds\":[" + tag.getId() + "," + publicTag.getId() + "],\"coverMediaId\":" + mediaId + "}";
        ResponseEntity<String> created = restTemplate.exchange("/api/admin/posts", HttpMethod.POST,
                new HttpEntity<>(body, adminHeaders), String.class);
        assertEquals(HttpStatus.CREATED, created.getStatusCode());
        long postId = ((Number) com.jayway.jsonpath.JsonPath.read(created.getBody(), "$.data.id")).longValue();
        String slug = com.jayway.jsonpath.JsonPath.read(created.getBody(), "$.data.slug");
        assertEquals(category.getId(), ((Number) com.jayway.jsonpath.JsonPath.read(created.getBody(), "$.data.categoryId")).longValue());
        assertEquals(publicTag.getId(), ((Number) com.jayway.jsonpath.JsonPath.read(created.getBody(), "$.data.tagIds[0]")).longValue());
        assertEquals(tag.getId(), ((Number) com.jayway.jsonpath.JsonPath.read(created.getBody(), "$.data.tagIds[1]")).longValue());
        assertEquals(2, (int) com.jayway.jsonpath.JsonPath.read(created.getBody(), "$.data.tags.length()"));
        assertEquals(mediaId, ((Number) com.jayway.jsonpath.JsonPath.read(created.getBody(), "$.data.coverMediaId")).longValue());
        String minimalPostJson = "{\"title\":\"无关联文章\",\"slug\":\"no-relations-" + System.nanoTime()
                + "\",\"bodyMarkdown\":\"# 无分类封面\",\"status\":\"draft\",\"visibility\":\"public\",\"tagIds\":[]}";
        ResponseEntity<String> minimalPost = restTemplate.exchange("/api/admin/posts", HttpMethod.POST,
                new HttpEntity<>(minimalPostJson, adminHeaders), String.class);
        assertEquals(HttpStatus.CREATED, minimalPost.getStatusCode(), minimalPost.getBody());
        assertNull(com.jayway.jsonpath.JsonPath.read(minimalPost.getBody(), "$.data.categoryId"));
        assertNull(com.jayway.jsonpath.JsonPath.read(minimalPost.getBody(), "$.data.coverMediaId"));
        long minimalPostId = ((Number) com.jayway.jsonpath.JsonPath.read(minimalPost.getBody(), "$.data.id")).longValue();
        assertEquals(HttpStatus.OK, restTemplate.exchange("/api/admin/posts/" + minimalPostId,
                HttpMethod.DELETE, new HttpEntity<>(adminHeaders), String.class).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, restTemplate.getForEntity("/api/posts/" + slug, String.class).getStatusCode());
        assertEquals(0, (int) com.jayway.jsonpath.JsonPath.read(
                restTemplate.getForEntity("/api/posts?q=测试摘要", String.class).getBody(), "$.data.total"));

        ResponseEntity<String> categoryInUse = restTemplate.exchange("/api/admin/categories/" + category.getId(),
                HttpMethod.DELETE, new HttpEntity<>(adminHeaders), String.class);
        assertEquals(HttpStatus.CONFLICT, categoryInUse.getStatusCode());
        ResponseEntity<String> tagInUse = restTemplate.exchange("/api/admin/tags/" + tag.getId(),
                HttpMethod.DELETE, new HttpEntity<>(adminHeaders), String.class);
        assertEquals(HttpStatus.CONFLICT, tagInUse.getStatusCode());
        ResponseEntity<String> publicTagInUse = restTemplate.exchange("/api/admin/tags/" + publicTag.getId(),
                HttpMethod.DELETE, new HttpEntity<>(adminHeaders), String.class);
        assertEquals(HttpStatus.CONFLICT, publicTagInUse.getStatusCode());
        ResponseEntity<String> mediaInUse = restTemplate.exchange("/api/admin/media/" + mediaId,
                HttpMethod.DELETE, new HttpEntity<>(adminHeaders), String.class);
        assertEquals(HttpStatus.CONFLICT, mediaInUse.getStatusCode());
        String updated = body.replace("星途测试文章", "更新后的星途文章").replace("post-test-", "updated-post-test-");
        ResponseEntity<String> updateResponse = restTemplate.exchange("/api/admin/posts/" + postId, HttpMethod.PUT,
                new HttpEntity<>(updated, adminHeaders), String.class);
        assertEquals(HttpStatus.OK, updateResponse.getStatusCode());
        ResponseEntity<String> published = restTemplate.exchange("/api/admin/posts/" + postId + "/status", HttpMethod.PATCH,
                new HttpEntity<>("{\"status\":\"published\"}", adminHeaders), String.class);
        assertEquals(HttpStatus.OK, published.getStatusCode());
        String publishedSlug = com.jayway.jsonpath.JsonPath.read(published.getBody(), "$.data.slug");
        ResponseEntity<String> publicList = restTemplate.getForEntity(
                "/api/posts?page=1&size=1&category=" + category.getSlug() + "&q=更新后的", String.class);
        assertEquals(1, (int) com.jayway.jsonpath.JsonPath.read(publicList.getBody(), "$.data.total"));
        assertEquals(publishedSlug, com.jayway.jsonpath.JsonPath.read(publicList.getBody(), "$.data.items[0].slug"));
        assertEquals("公开优先标签", com.jayway.jsonpath.JsonPath.read(publicList.getBody(), "$.data.items[0].tags[0]"));
        assertEquals(1, (int) com.jayway.jsonpath.JsonPath.read(publicList.getBody(), "$.data.items[0].tags.length()"));
        ResponseEntity<String> publicDetail = restTemplate.getForEntity("/api/posts/" + publishedSlug, String.class);
        assertEquals(HttpStatus.OK, publicDetail.getStatusCode());
        assertEquals(1, (int) com.jayway.jsonpath.JsonPath.read(publicDetail.getBody(), "$.data.tags.length()"));
        ResponseEntity<String> adminList = restTemplate.exchange("/api/admin/posts?page=1&size=1&status=published",
                HttpMethod.GET, new HttpEntity<>(adminHeaders), String.class);
        assertEquals(1, (int) com.jayway.jsonpath.JsonPath.read(adminList.getBody(), "$.data.total"));

        HttpHeaders publicWriteHeaders = jsonHeaders();
        publicWriteHeaders.set("Cookie", csrfCookie);
        publicWriteHeaders.set("X-XSRF-TOKEN", csrfToken);
        ResponseEntity<String> pendingComment = restTemplate.exchange("/api/posts/" + publishedSlug + "/comments",
                HttpMethod.POST, new HttpEntity<>("{\"name\":\"访客\",\"body\":\"等待审核的评论\"}", publicWriteHeaders), String.class);
        assertEquals(HttpStatus.ACCEPTED, pendingComment.getStatusCode());
        long commentId = ((Number) com.jayway.jsonpath.JsonPath.read(pendingComment.getBody(), "$.data.id")).longValue();
        ResponseEntity<String> hiddenComments = restTemplate.getForEntity(
                "/api/posts/" + publishedSlug + "/comments", String.class);
        assertEquals(0, (int) com.jayway.jsonpath.JsonPath.read(hiddenComments.getBody(), "$.data.total"));
        ResponseEntity<String> commentQueue = restTemplate.exchange("/api/admin/comments?page=1&size=20&status=pending",
                HttpMethod.GET, new HttpEntity<>(adminHeaders), String.class);
        assertEquals(1, (int) com.jayway.jsonpath.JsonPath.read(commentQueue.getBody(), "$.data.total"));
        ResponseEntity<String> approved = restTemplate.exchange("/api/admin/comments/" + commentId + "/status",
                HttpMethod.PATCH, new HttpEntity<>("{\"status\":\"approved\"}", adminHeaders), String.class);
        assertEquals(HttpStatus.OK, approved.getStatusCode());
        ResponseEntity<String> visibleComments = restTemplate.getForEntity(
                "/api/posts/" + publishedSlug + "/comments", String.class);
        assertEquals("等待审核的评论", com.jayway.jsonpath.JsonPath.read(visibleComments.getBody(), "$.data.items[0].body"));

        ResponseEntity<String> guestbook = restTemplate.exchange("/api/messages", HttpMethod.POST,
                new HttpEntity<>("{\"source\":\"guestbook\",\"name\":\"访客甲\",\"subject\":\"首页留言\",\"body\":\"你好\"}", publicWriteHeaders), String.class);
        ResponseEntity<String> contact = restTemplate.exchange("/api/messages", HttpMethod.POST,
                new HttpEntity<>("{\"source\":\"contact\",\"name\":\"访客乙\",\"subject\":\"联系主题\",\"body\":\"联系内容\"}", publicWriteHeaders), String.class);
        assertEquals(HttpStatus.ACCEPTED, guestbook.getStatusCode());
        assertEquals(HttpStatus.ACCEPTED, contact.getStatusCode());
        ResponseEntity<String> contactMessages = restTemplate.exchange("/api/admin/messages?page=1&size=20&source=contact&status=new",
                HttpMethod.GET, new HttpEntity<>(adminHeaders), String.class);
        assertEquals(1, (int) com.jayway.jsonpath.JsonPath.read(contactMessages.getBody(), "$.data.total"));
        long messageId = ((Number) com.jayway.jsonpath.JsonPath.read(contactMessages.getBody(), "$.data.items[0].id")).longValue();
        ResponseEntity<String> updatedMessage = restTemplate.exchange("/api/admin/messages/" + messageId,
                HttpMethod.PATCH, new HttpEntity<>("{\"status\":\"resolved\",\"adminNote\":\"已回复\"}", adminHeaders), String.class);
        assertEquals(HttpStatus.OK, updatedMessage.getStatusCode());
        ResponseEntity<String> dashboard = restTemplate.exchange("/api/admin/dashboard", HttpMethod.GET,
                new HttpEntity<>(adminHeaders), String.class);
        assertEquals(HttpStatus.OK, dashboard.getStatusCode());
        assertTrue(((Number) com.jayway.jsonpath.JsonPath.read(dashboard.getBody(), "$.data.publishedPosts")).longValue() >= 1);
        assertTrue(((Number) com.jayway.jsonpath.JsonPath.read(dashboard.getBody(), "$.data.pendingComments")).longValue() >= 0);

        String siteSettingsJson = "{\"siteTitle\":\"亿轨星途\",\"heroTitle\":\"出发\","
                + "\"socialLinks\":[{\"platform\":\"github\",\"label\":\"代码\",\"url\":\"https://github.com/example\",\"sortOrder\":1,\"enabled\":true},"
                + "{\"platform\":\"facebook\",\"label\":\"Facebook\",\"url\":\"https://facebook.com/example\",\"sortOrder\":2,\"enabled\":true},"
                + "{\"platform\":\"x\",\"label\":\"隐藏\",\"url\":\"https://x.com/example\",\"sortOrder\":3,\"enabled\":false}],"
                + "\"footerLinks\":[],\"gallery\":[{\"mediaId\":" + mediaId
                + ",\"title\":\"测试图库\",\"description\":\"图库测试\",\"sortOrder\":1,\"enabled\":true}],"
                + "\"heroCharacters\":[{\"name\":\"固定素材\",\"imageMediaId\":999,\"dialogue\":[],\"sortOrder\":1,\"enabled\":true}],"
                + "\"featuredPostSlugs\":[\"" + publishedSlug + "\"],"
                + "\"homeTestimonials\":[{\"name\":\"访客甲\",\"text\":\"一条公开留言\",\"sortOrder\":2,\"enabled\":true},"
                + "{\"name\":\"访客乙\",\"text\":\"一条未启用留言\",\"sortOrder\":1,\"enabled\":false}]}";
        ResponseEntity<String> savedSettings = restTemplate.exchange("/api/admin/site-settings", HttpMethod.PUT,
                new HttpEntity<>(siteSettingsJson, adminHeaders), String.class);
        assertEquals(HttpStatus.OK, savedSettings.getStatusCode());
        ResponseEntity<String> publicSettings = restTemplate.getForEntity("/api/site", String.class);
        assertEquals("亿轨星途", com.jayway.jsonpath.JsonPath.read(publicSettings.getBody(), "$.data.siteTitle"));
        assertEquals(2, (int) com.jayway.jsonpath.JsonPath.read(publicSettings.getBody(), "$.data.socialLinks.length()"));
        assertEquals("https://facebook.com/example", com.jayway.jsonpath.JsonPath.read(publicSettings.getBody(), "$.data.socialLinks[1].url"));
        assertEquals(publishedSlug, com.jayway.jsonpath.JsonPath.read(publicSettings.getBody(), "$.data.featuredPostSlugs[0]"));
        assertEquals(1, (int) com.jayway.jsonpath.JsonPath.read(publicSettings.getBody(), "$.data.homeTestimonials.length()"));
        assertEquals("访客甲", com.jayway.jsonpath.JsonPath.read(publicSettings.getBody(), "$.data.homeTestimonials[0].name"));
        assertFalse(((java.util.Map<?, ?>) com.jayway.jsonpath.JsonPath.read(publicSettings.getBody(), "$.data")).containsKey("heroCharacters"));
        ResponseEntity<String> adminSettings = restTemplate.exchange("/api/admin/site-settings", HttpMethod.GET,
                new HttpEntity<>(adminHeaders), String.class);
        assertFalse(((java.util.Map<?, ?>) com.jayway.jsonpath.JsonPath.read(adminSettings.getBody(), "$.data")).containsKey("heroCharacters"));
        String uploadedMediaUrl = (String) com.jayway.jsonpath.JsonPath.read(uploadedMedia.getBody(), "$.data.url");
        String configuredGalleryUrl = (String) com.jayway.jsonpath.JsonPath.read(adminSettings.getBody(), "$.data.gallery[0].url");
        assertEquals(uploadedMediaUrl, configuredGalleryUrl);
        ResponseEntity<String> mediaUsedByGallery = restTemplate.exchange("/api/admin/media/" + mediaId,
                HttpMethod.DELETE, new HttpEntity<>(adminHeaders), String.class);
        assertEquals(HttpStatus.CONFLICT, mediaUsedByGallery.getStatusCode());

        ResponseEntity<String> withdrawn = restTemplate.exchange("/api/admin/posts/" + postId + "/status", HttpMethod.PATCH,
                new HttpEntity<>("{\"status\":\"draft\"}", adminHeaders), String.class);
        assertEquals(HttpStatus.OK, withdrawn.getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, restTemplate.getForEntity("/api/posts/" + publishedSlug, String.class).getStatusCode());
        ResponseEntity<String> deleted = restTemplate.exchange("/api/admin/posts/" + postId,
                HttpMethod.DELETE, new HttpEntity<>(adminHeaders), String.class);
        assertEquals(HttpStatus.OK, deleted.getStatusCode());
        ResponseEntity<String> settingsAfterPostDelete = restTemplate.exchange("/api/admin/site-settings",
                HttpMethod.GET, new HttpEntity<>(adminHeaders), String.class);
        assertEquals(0, (int) com.jayway.jsonpath.JsonPath.read(settingsAfterPostDelete.getBody(), "$.data.featuredPostSlugs.length()"));
        assertEquals(HttpStatus.OK, restTemplate.exchange("/api/admin/categories/" + category.getId(),
                HttpMethod.DELETE, new HttpEntity<>(adminHeaders), String.class).getStatusCode());
        assertEquals(HttpStatus.OK, restTemplate.exchange("/api/admin/tags/" + tag.getId(),
                HttpMethod.DELETE, new HttpEntity<>(adminHeaders), String.class).getStatusCode());
        assertEquals(HttpStatus.OK, restTemplate.exchange("/api/admin/tags/" + publicTag.getId(),
                HttpMethod.DELETE, new HttpEntity<>(adminHeaders), String.class).getStatusCode());
        ResponseEntity<String> mediaList = restTemplate.exchange("/api/admin/media?page=1&size=10&q=cover.png",
                HttpMethod.GET, new HttpEntity<>(adminHeaders), String.class);
        assertEquals(1, (int) com.jayway.jsonpath.JsonPath.read(mediaList.getBody(), "$.data.total"));
        String activeGallerySettings = "{\"socialLinks\":[],\"footerLinks\":[],\"gallery\":[{\"mediaId\":"
                + mediaId + ",\"title\":\"图片墙中的图片\",\"enabled\":true}],\"heroCharacters\":[],\"featuredPostSlugs\":[]}";
        assertEquals(HttpStatus.OK, restTemplate.exchange("/api/admin/site-settings", HttpMethod.PUT,
                new HttpEntity<>(activeGallerySettings, adminHeaders), String.class).getStatusCode());
        assertEquals(HttpStatus.OK, restTemplate.exchange("/api/admin/media/" + mediaId,
                HttpMethod.DELETE, new HttpEntity<>(adminHeaders), String.class).getStatusCode());
        ResponseEntity<String> cleanedSettings = restTemplate.exchange("/api/admin/site-settings", HttpMethod.GET,
                new HttpEntity<>(adminHeaders), String.class);
        assertEquals(0, (int) com.jayway.jsonpath.JsonPath.read(cleanedSettings.getBody(), "$.data.gallery.length()"));
    }

    private HttpHeaders jsonHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    private String cookieValue(ResponseEntity<?> response, String name) {
        return response.getHeaders().getOrEmpty(HttpHeaders.SET_COOKIE).stream()
                .filter(value -> value.startsWith(name + "="))
                .map(value -> value.substring(0, value.indexOf(';')))
                .findFirst()
                .orElse(null);
    }
}
