package com.inncosa.rentals.photos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.inncosa.rentals.shared.test.AbstractPostgresIntegrationTest;
import com.inncosa.rentals.photos.service.PhotoCleanupService;
import com.inncosa.rentals.photos.PhotoStorageFailureConfiguration.ControlledPhotoStorage;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.utility.DockerImageName;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.S3Exception;

@SpringBootTest(properties = "app.security.public-photos-api=true")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PhotoStorageFailureConfiguration.class)
class PhotosIntegrationTest extends AbstractPostgresIntegrationTest {
    private static final String BUCKET = "inncosa-photos-test";
    private static final Duration TIMEOUT = Duration.ofSeconds(20);
    @Container
    static final GenericContainer<?> MINIO = new GenericContainer<>(DockerImageName.parse("quay.io/minio/minio:latest"))
            .withEnv("MINIO_ROOT_USER", "minioadmin")
            .withEnv("MINIO_ROOT_PASSWORD", "minioadmin")
            .withExposedPorts(9000)
            .withCommand("server", "/data")
            .waitingFor(Wait.forHttp("/minio/health/live").forPort(9000));

    @DynamicPropertySource
    static void storageProperties(DynamicPropertyRegistry registry) {
        registry.add("app.photos.endpoint", PhotosIntegrationTest::endpoint);
        registry.add("app.photos.public-endpoint", PhotosIntegrationTest::endpoint);
        registry.add("app.photos.bucket", () -> BUCKET);
        registry.add("app.photos.region", () -> "us-east-1");
        registry.add("app.photos.access-key", () -> "minioadmin");
        registry.add("app.photos.secret-key", () -> "minioadmin");
        registry.add("app.photos.path-style", () -> true);
    }

    private static String endpoint() { return "http://" + MINIO.getHost() + ":" + MINIO.getMappedPort(9000); }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired S3Client storage;
    @Autowired PhotoCleanupService cleanup;
    @Autowired ControlledPhotoStorage faults;
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();

    @BeforeEach
    void ensurePrivateBucket() {
        faults.reset();
        try { storage.headBucket(request -> request.bucket(BUCKET)); }
        catch (S3Exception missing) {
            if (missing.statusCode() != 404) throw missing;
            storage.createBucket(request -> request.bucket(BUCKET));
        }
    }

    @Test
    void uploadsDirectlyAndReadsOnlyThroughTemporaryAuthorization() throws Exception {
        String equipment = machine();
        byte[] image = image(32, 24);
        JsonNode upload = prepare(equipmentUploads(equipment), image);
        assertThat(upload.get("method").asText()).isEqualTo("PUT");
        assertThat(upload.get("confirmed").asBoolean()).isFalse();
        assertThat(upload.get("expiresAt").asText()).isNotBlank();
        putFile(upload, image);
        JsonNode photo = confirm(upload);
        assertThat(photo.get("equipmentId").asText()).isEqualTo(equipment);
        assertThat(photo.get("photoType").asText()).isEqualTo("EQUIPMENT");
        assertThat(photo.get("fileSize").asLong()).isEqualTo(image.length);
        assertThat(photo.get("createdBy").asText()).isEqualTo("system");
        JsonNode authorized = readUrl(photo);
        assertThat(download(authorized.get("url").asText()).body()).isEqualTo(image);
        assertThat(download(unsigned(authorized.get("url").asText())).statusCode()).isEqualTo(403);
        mvc.perform(get("/api/v1/equipment/{id}/photos", equipment))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(photo.get("id").asText()));
        assertThat(jdbc.queryForObject("select count(*) from audit_logs where entity_type = 'PHOTO' and entity_id = ?",
                Integer.class, UUID.fromString(photo.get("id").asText()))).isEqualTo(1);
    }

    @Test
    void pendingUploadsAreNotVisibleOrReadable() throws Exception {
        String equipment = machine();
        JsonNode upload = prepare(equipmentUploads(equipment), image(8, 8));
        mvc.perform(get("/api/v1/equipment/{id}/photos", equipment))
                .andExpect(status().isOk()).andExpect(content().json("[]"));
        mvc.perform(get("/api/v1/photos/{id}/read-url", upload.get("photoId").asText()))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/photos/{id}/confirm", upload.get("photoId").asText()))
                .andExpect(status().isConflict());
    }

    @Test
    void replacementRemovesOldBytesAndReconfirmationDoesNotRestoreOldPrincipal() throws Exception {
        String equipment = machine();
        byte[] firstBytes = image(10, 10);
        JsonNode firstUpload = prepare(equipmentUploads(equipment), firstBytes);
        putFile(firstUpload, firstBytes);
        JsonNode first = confirm(firstUpload);
        String previousReadUrl = readUrl(first).get("url").asText();
        byte[] nextBytes = image(20, 10);
        JsonNode nextUpload = prepare(equipmentUploads(equipment), nextBytes);
        putFile(nextUpload, nextBytes);
        JsonNode next = confirm(nextUpload);
        confirm(firstUpload);
        mvc.perform(get("/api/v1/equipment/{id}/photos", equipment))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(next.get("id").asText()));
        assertThat(download(previousReadUrl).statusCode()).isEqualTo(404);
        assertThat(download(readUrl(next).get("url").asText()).body()).isEqualTo(nextBytes);
        assertThat(jdbc.queryForObject("select count(*) from photos where id = ?", Integer.class,
                UUID.fromString(first.get("id").asText()))).isEqualTo(1);
    }

    @Test
    void failedOldFileDeletionDoesNotUndoTheReplacementAndCanBeRetried() throws Exception {
        String equipment = machine();
        byte[] image = image(10, 10);
        JsonNode oldUpload = prepare(equipmentUploads(equipment), image);
        putFile(oldUpload, image);
        JsonNode oldPhoto = confirm(oldUpload);
        String oldUrl = readUrl(oldPhoto).get("url").asText();
        JsonNode equipmentData = json.readTree(mvc.perform(get("/api/v1/equipment/{id}", equipment))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        faults.blockDelete(equipmentData.get("mainPhotoKey").asText());
        JsonNode replacement;
        try {
            JsonNode upload = prepare(equipmentUploads(equipment), image);
            putFile(upload, image);
            replacement = confirm(upload);
            mvc.perform(get("/api/v1/equipment/{id}/photos", equipment))
                    .andExpect(jsonPath("$[0].id").value(replacement.get("id").asText()));
            assertThat(download(oldUrl).statusCode()).isEqualTo(200);
            assertThat(cleanup.candidates()).contains(UUID.fromString(oldPhoto.get("id").asText()));
        } finally { faults.reset(); }
        cleanup.clean(UUID.fromString(oldPhoto.get("id").asText()));
        assertThat(download(oldUrl).statusCode()).isEqualTo(404);
        assertThat(download(readUrl(replacement).get("url").asText()).body()).isEqualTo(image);
    }

    @Test
    void rollbackAfterPromotionRemovesNewBytesAndPreservesThePreviousPrincipal() throws Exception {
        String equipment = machine();
        byte[] image = image(10, 10);
        JsonNode oldUpload = prepare(equipmentUploads(equipment), image);
        putFile(oldUpload, image);
        JsonNode previous = confirm(oldUpload);
        JsonNode upload = prepare(equipmentUploads(equipment), image);
        putFile(upload, image);
        faults.failAfterNextPromotion();
        mvc.perform(post("/api/v1/photos/{id}/confirm", upload.get("photoId").asText()))
                .andExpect(status().isServiceUnavailable());
        assertThat(faults.failedDestination()).isNotBlank();
        assertThatThrownBy(() -> storage.headObject(request -> request.bucket(BUCKET).key(faults.failedDestination())))
                .isInstanceOfSatisfying(S3Exception.class, exception -> assertThat(exception.statusCode()).isEqualTo(404));
        mvc.perform(get("/api/v1/equipment/{id}/photos", equipment))
                .andExpect(jsonPath("$[0].id").value(previous.get("id").asText()));
        assertThat(download(readUrl(previous).get("url").asText()).body()).isEqualTo(image);
        assertThat(confirm(upload).get("id")).isEqualTo(upload.get("photoId"));
    }

    @Test
    void reusingTheUploadUrlCannotOverwritePublishedBytes() throws Exception {
        byte[] image = image(18, 18);
        JsonNode upload = prepare(equipmentUploads(machine()), image);
        putFile(upload, image);
        JsonNode photo = confirm(upload);
        String key = URI.create(upload.get("url").asText()).getPath().substring(BUCKET.length() + 2);
        // Signed URLs remain reusable until expiry, so confirmed bytes must live at another key.
        storage.putObject(builder -> builder.bucket(BUCKET).key(key).contentType("image/png"),
                RequestBody.fromBytes(image(20, 20)));
        assertThat(download(readUrl(photo).get("url").asText()).body()).isEqualTo(image);
    }

    @Test
    void uploadAndConfirmationRetriesDoNotCreateDuplicatePhotos() throws Exception {
        String equipment = machine();
        byte[] image = image(12, 12);
        Map<String, Object> request = uploadRequest(image);
        JsonNode first = create(equipmentUploads(equipment), request);
        JsonNode repeated = create(equipmentUploads(equipment), request);
        assertThat(repeated.get("photoId")).isEqualTo(first.get("photoId"));
        putFile(first, image);
        JsonNode photo = confirm(first);
        assertThat(confirm(first)).isEqualTo(photo);
        JsonNode readyRetry = create(equipmentUploads(equipment), request);
        assertThat(readyRetry.get("photoId")).isEqualTo(first.get("photoId"));
        assertThat(readyRetry.get("confirmed").asBoolean()).isTrue();
        assertThat(jdbc.queryForObject("select count(*) from photos where equipment_id = ?", Integer.class,
                UUID.fromString(equipment))).isEqualTo(1);
        request.put("fileSize", image.length + 1);
        mvc.perform(post(equipmentUploads(equipment)).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(request))).andExpect(status().isConflict());
    }

    @Test
    void expiredSessionsCannotConfirmOrReuseTheOriginalRequest() throws Exception {
        byte[] image = image(8, 8);
        String target = equipmentUploads(machine());
        Map<String, Object> request = uploadRequest(image);
        JsonNode upload = create(target, request);
        putFile(upload, image);
        jdbc.update("update photos set created_at = current_timestamp - interval '20 minutes', "
                        + "expires_at = current_timestamp - interval '5 minutes' where id = ?",
                UUID.fromString(upload.get("photoId").asText()));
        mvc.perform(post("/api/v1/photos/{id}/confirm", upload.get("photoId").asText()))
                .andExpect(status().isConflict());
        mvc.perform(post(target).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(request)))
                .andExpect(status().isConflict());
    }

    @Test
    void maintenanceExpiresAbandonedUploadsWithoutRemovingConfirmedEvidence() throws Exception {
        byte[] image = image(8, 8);
        JsonNode abandoned = prepare(equipmentUploads(machine()), image);
        putFile(abandoned, image);
        UUID pendingId = UUID.fromString(abandoned.get("photoId").asText());
        jdbc.update("update photos set created_at = current_timestamp - interval '25 hours', "
                        + "expires_at = current_timestamp - interval '24 hours' where id = ?", pendingId);
        JsonNode rental = rental(machine());
        String rentalId = rental.get("id").asText();
        mvc.perform(post("/api/v1/rentals/{id}/confirm", rentalId)).andExpect(status().isOk());
        String target = evidencePath(rentalId, rental.get("items").get(0).get("id").asText()) + "/uploads";
        Map<String, Object> request = uploadRequest(image);
        request.put("photoType", "RETURN");
        JsonNode uploaded = create(target, request);
        putFile(uploaded, image);
        JsonNode evidence = confirm(uploaded);
        assertThat(cleanup.candidates()).contains(pendingId);
        cleanup.clean(pendingId);
        cleanup.clean(UUID.fromString(evidence.get("id").asText()));
        String stagingKey = URI.create(abandoned.get("url").asText()).getPath().substring(BUCKET.length() + 2);
        assertThatThrownBy(() -> storage.headObject(object -> object.bucket(BUCKET).key(stagingKey)))
                .isInstanceOfSatisfying(S3Exception.class, exception -> assertThat(exception.statusCode()).isEqualTo(404));
        mvc.perform(post("/api/v1/photos/{id}/confirm", pendingId)).andExpect(status().isConflict());
        assertThat(download(readUrl(evidence).get("url").asText()).body()).isEqualTo(image);
    }

    @ParameterizedTest
    @ValueSource(strings = {"image/gif", "image/svg+xml", "text/plain"})
    void rejectsUnsupportedUploadTypes(String contentType) throws Exception {
        Map<String, Object> request = uploadRequest(image(2, 2));
        request.put("contentType", contentType);
        mvc.perform(post(equipmentUploads(machine())).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(request))).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1, 2_097_153})
    void rejectsDeclaredSizesOutsideTheFinalImageLimit(long size) throws Exception {
        Map<String, Object> request = uploadRequest(image(2, 2));
        request.put("fileSize", size);
        mvc.perform(post(equipmentUploads(machine())).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(request))).andExpect(status().isBadRequest());
    }

    @Test
    void confirmationRejectsCorruptImageDespiteItsPngContentType() throws Exception {
        byte[] invalid = "this is not a photograph".getBytes(StandardCharsets.UTF_8);
        JsonNode upload = prepare(equipmentUploads(machine()), invalid);
        putFile(upload, invalid);
        mvc.perform(post("/api/v1/photos/{id}/confirm", upload.get("photoId").asText()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void confirmationRejectsActualFormatThatDoesNotMatchTheDeclaration() throws Exception {
        byte[] image = image(4, 4);
        Map<String, Object> request = uploadRequest(image);
        request.put("contentType", "image/jpeg");
        JsonNode upload = create(equipmentUploads(machine()), request);
        putFile(upload, image);
        mvc.perform(post("/api/v1/photos/{id}/confirm", upload.get("photoId").asText()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void confirmationChecksActualSizeInsteadOfTrustingUploadMetadata() throws Exception {
        byte[] image = image(4, 4);
        Map<String, Object> request = uploadRequest(image);
        request.put("fileSize", image.length + 1);
        JsonNode upload = create(equipmentUploads(machine()), request);
        // Simulate altered storage independently of what the signed client headers allow.
        String key = URI.create(upload.get("url").asText()).getPath().substring(BUCKET.length() + 2);
        storage.putObject(builder -> builder.bucket(BUCKET).key(key).contentType("image/png"), RequestBody.fromBytes(image));
        mvc.perform(post("/api/v1/photos/{id}/confirm", upload.get("photoId").asText()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void confirmationRejectsStoredObjectsLargerThanTwoMegabytes() throws Exception {
        String equipment = machine();
        JsonNode upload = prepare(equipmentUploads(equipment), image(4, 4));
        String key = URI.create(upload.get("url").asText()).getPath().substring(BUCKET.length() + 2);
        storage.putObject(builder -> builder.bucket(BUCKET).key(key).contentType("image/png"),
                RequestBody.fromBytes(new byte[2 * 1024 * 1024 + 1]));
        mvc.perform(post("/api/v1/photos/{id}/confirm", upload.get("photoId").asText()))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/equipment/{id}/photos", equipment)).andExpect(content().json("[]"));
    }

    @Test
    void confirmationRejectsImagesBeyondTheDimensionLimit() throws Exception {
        byte[] image = image(1601, 2);
        JsonNode upload = prepare(equipmentUploads(machine()), image);
        putFile(upload, image);
        mvc.perform(post("/api/v1/photos/{id}/confirm", upload.get("photoId").asText()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void evidenceRequiresConfirmedRentalAndRemainsAssociatedWithItsOwnItem() throws Exception {
        JsonNode rental = rental(machine());
        String rentalId = rental.get("id").asText();
        String item = rental.get("items").get(0).get("id").asText();
        String evidence = evidencePath(rentalId, item);
        byte[] image = image(8, 8);
        Map<String, Object> request = uploadRequest(image);
        request.put("photoType", "DELIVERY");
        mvc.perform(post(evidence + "/uploads").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(request))).andExpect(status().isConflict());
        mvc.perform(post("/api/v1/rentals/{id}/confirm", rentalId)).andExpect(status().isOk());
        JsonNode upload = create(evidence + "/uploads", request);
        putFile(upload, image);
        JsonNode delivery = confirm(upload);
        assertThat(delivery.get("rentalId").asText()).isEqualTo(rentalId);
        assertThat(delivery.get("rentalItemId").asText()).isEqualTo(item);
        request = uploadRequest(image);
        request.put("photoType", "DELIVERY");
        JsonNode another = create(evidence + "/uploads", request);
        putFile(another, image);
        confirm(another);
        request = uploadRequest(image);
        request.put("photoType", "RETURN");
        JsonNode returned = create(evidence + "/uploads", request);
        putFile(returned, image);
        confirm(returned);
        mvc.perform(get(evidence)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(3));
        JsonNode otherRental = rental(machine());
        mvc.perform(post("/api/v1/rentals/{id}/confirm", otherRental.get("id").asText())).andExpect(status().isOk());
        mvc.perform(post(evidencePath(otherRental.get("id").asText(), item) + "/uploads")
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(request)))
                .andExpect(status().isNotFound());
        int deletion = mvc.perform(delete("/api/v1/photos/{id}", delivery.get("id").asText()))
                .andReturn().getResponse().getStatus();
        assertThat(deletion).isIn(403, 404, 405);
        mvc.perform(get(evidence)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void simultaneousConfirmationCreatesOnlyOnePublishedPhotoAndAuditEntry() throws Exception {
        String equipment = machine();
        byte[] image = image(16, 16);
        JsonNode upload = prepare(equipmentUploads(equipment), image);
        putFile(upload, image);
        ExecutorService workers = Executors.newFixedThreadPool(2);
        CyclicBarrier ready = new CyclicBarrier(2);
        try {
            Callable<JsonNode> confirm = () -> { ready.await(10, TimeUnit.SECONDS); return confirm(upload); };
            Future<JsonNode> first = workers.submit(confirm);
            Future<JsonNode> second = workers.submit(confirm);
            assertThat(first.get(30, TimeUnit.SECONDS)).isEqualTo(second.get(30, TimeUnit.SECONDS));
        } finally {
            workers.shutdownNow();
            assertThat(workers.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        }
        mvc.perform(get("/api/v1/equipment/{id}/photos", equipment))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        assertThat(jdbc.queryForObject("select count(*) from audit_logs where entity_type = 'PHOTO' and entity_id = ?",
                Integer.class, UUID.fromString(upload.get("photoId").asText()))).isEqualTo(1);
    }

    @Test
    void simultaneousReplacementsPublishOnePrincipalWithoutLosingEitherMetadataRecord() throws Exception {
        String equipment = machine();
        byte[] image = image(16, 16);
        JsonNode first = prepare(equipmentUploads(equipment), image);
        JsonNode second = prepare(equipmentUploads(equipment), image);
        putFile(first, image);
        putFile(second, image);
        ExecutorService workers = Executors.newFixedThreadPool(2);
        CyclicBarrier ready = new CyclicBarrier(2);
        try {
            Future<JsonNode> firstResult = workers.submit(() -> { ready.await(10, TimeUnit.SECONDS); return confirm(first); });
            Future<JsonNode> secondResult = workers.submit(() -> { ready.await(10, TimeUnit.SECONDS); return confirm(second); });
            assertThat(firstResult.get(30, TimeUnit.SECONDS).get("id")).isEqualTo(first.get("photoId"));
            assertThat(secondResult.get(30, TimeUnit.SECONDS).get("id")).isEqualTo(second.get("photoId"));
        } finally {
            workers.shutdownNow();
            assertThat(workers.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        }
        JsonNode published = json.readTree(mvc.perform(get("/api/v1/equipment/{id}/photos", equipment))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andReturn().getResponse().getContentAsString()).get(0);
        assertThat(published.get("id").asText()).isIn(first.get("photoId").asText(), second.get("photoId").asText());
        assertThat(download(readUrl(published).get("url").asText()).body()).isEqualTo(image);
        assertThat(jdbc.queryForObject("select count(*) from photos where equipment_id = ?", Integer.class,
                UUID.fromString(equipment))).isEqualTo(2);
    }

    @Test
    void arbitraryObjectKeysCannotBypassThePhotoWorkflow() throws Exception {
        mvc.perform(post("/api/v1/equipment").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Machine\",\"description\":\"Equipment\",\"mainPhotoKey\":\"photos/another-machine.webp\"}"))
                .andExpect(status().isBadRequest());
        String equipment = machine();
        mvc.perform(put("/api/v1/equipment/{id}", equipment).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Machine\",\"description\":\"Equipment\",\"mainPhotoKey\":\"photos/another-machine.webp\"}"))
                .andExpect(status().isBadRequest());
    }

    private String machine() throws Exception {
        return create("/api/v1/equipment", Map.of("name", "Photo fixture", "description", "Equipment fixture"))
                .get("id").asText();
    }

    private JsonNode rental(String equipment) throws Exception {
        String client = create("/api/v1/clients", Map.of("name", "Photo client", "identityNumber", UUID.randomUUID().toString().substring(0, 30),
                "phone", "9999-0000")).get("id").asText();
        Map<String, Object> item = Map.of("equipmentId", equipment, "pricingType", "DAILY", "unitPrice", 100,
                "quantity", 2, "startDate", "2031-01-03", "expectedReturnDate", "2031-01-05");
        return create("/api/v1/rentals", Map.of("clientId", client, "items", List.of(item)));
    }

    private JsonNode prepare(String url, byte[] image) throws Exception { return create(url, uploadRequest(image)); }

    private Map<String, Object> uploadRequest(byte[] image) {
        return new HashMap<>(Map.of("requestId", UUID.randomUUID(), "contentType", "image/png", "fileSize", image.length));
    }

    private JsonNode create(String url, Object body) throws Exception {
        return json.readTree(mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }

    private JsonNode confirm(JsonNode upload) throws Exception {
        return json.readTree(mvc.perform(post("/api/v1/photos/{id}/confirm", upload.get("photoId").asText()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    private JsonNode readUrl(JsonNode photo) throws Exception {
        return json.readTree(mvc.perform(get("/api/v1/photos/{id}/read-url", photo.get("id").asText()))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                .andReturn().getResponse().getContentAsString());
    }

    private void putFile(JsonNode upload, byte[] bytes) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(upload.get("url").asText())).timeout(TIMEOUT)
                .PUT(HttpRequest.BodyPublishers.ofByteArray(bytes));
        upload.get("headers").fields().forEachRemaining(header -> {
            if (!Set.of("host", "content-length").contains(header.getKey().toLowerCase(Locale.ROOT))) {
                request.header(header.getKey(), header.getValue().asText());
            }
        });
        assertThat(http.send(request.build(), HttpResponse.BodyHandlers.discarding()).statusCode()).isBetween(200, 299);
    }

    private HttpResponse<byte[]> download(String url) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create(url)).timeout(TIMEOUT).GET().build(), HttpResponse.BodyHandlers.ofByteArray());
    }

    private static String unsigned(String signed) throws Exception {
        URI uri = URI.create(signed);
        return new URI(uri.getScheme(), uri.getAuthority(), uri.getPath(), null, null).toString();
    }

    private static byte[] image(int width, int height) throws Exception {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        image.setRGB(0, 0, 0x123456);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        assertThat(ImageIO.write(image, "png", bytes)).isTrue();
        return bytes.toByteArray();
    }

    private static String equipmentUploads(String equipment) { return "/api/v1/equipment/" + equipment + "/photos/uploads"; }
    private static String evidencePath(String rental, String item) { return "/api/v1/rentals/" + rental + "/items/" + item + "/photos"; }
}
