package uz.mentr.api.upload;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import uz.mentr.api.access.AccessScopeService;
import uz.mentr.api.auth.AuthenticatedPrincipal;
import uz.mentr.api.common.exception.ApiException;
import uz.mentr.api.homework.HomeworkAttachmentRepository;
import uz.mentr.api.homework.HomeworkSubmissionFileRepository;
import uz.mentr.api.messaging.MessageAttachmentRepository;
import uz.mentr.api.teacher.TeacherServiceImpl;
import uz.mentr.api.upload.dto.ConfirmUploadRequest;
import uz.mentr.api.upload.dto.CreateUploadUrlRequest;
import uz.mentr.api.upload.dto.UploadTargetResponse;
import uz.mentr.api.upload.dto.UploadedFileResponse;
import uz.mentr.api.user.UserRole;
import uz.mentr.api.user.profile.StudentProfile;
import uz.mentr.api.user.profile.TeacherProfile;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FilesServiceImpl implements FilesService {

    private static final long SIGNED_UPLOAD_EXPIRES_SECONDS = 2 * 60 * 60;
    private static final String UPLOAD_METHOD = "PUT";
    private static final String CACHE_CONTROL = "3600";

    private final UploadedFileRepository uploadedFileRepository;
    private final HomeworkAttachmentRepository homeworkAttachmentRepository;
    private final HomeworkSubmissionFileRepository homeworkSubmissionFileRepository;
    private final MessageAttachmentRepository messageAttachmentRepository;
    private final TeacherServiceImpl teacherService;
    private final AccessScopeService accessScopeService;
    private final RestClient.Builder restClientBuilder;

    @Value("${app.files.supabase.url:}")
    private String supabaseUrl;

    @Value("${app.files.supabase.service-role-key:}")
    private String supabaseServiceRoleKey;

    @Value("${app.files.supabase.default-bucket:mentr-files}")
    private String defaultBucket;

    @Value("${app.files.supabase.avatar-bucket:}")
    private String avatarBucket;

    @Override
    @Transactional(readOnly = true)
    public UploadTargetResponse createUploadUrl(AuthenticatedPrincipal principal, CreateUploadUrlRequest request) {
        ensureStorageConfigured();
        assertUploadAllowed(principal.role(), request.getOwnerType());

        ValidatedFile validatedFile = validateFile(
                request.getOriginalName(),
                request.getMimeType(),
                request.getFileSize(),
                request.getOwnerType()
        );

        UUID teacherId = resolveTeacherId(principal);
        String bucketName = resolveBucket(request.getOwnerType());
        String filePath = buildStoragePath(request.getOwnerType(), teacherId, principal.userId(), validatedFile.safeFileName());
        String uploadUrl = createSignedUploadUrl(bucketName, filePath);

        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("x-upsert", "false");
        headers.put("content-type", validatedFile.mimeType());
        headers.put("cache-control", CACHE_CONTROL);

        return UploadTargetResponse.builder()
                .ownerType(request.getOwnerType().getValue())
                .bucketName(bucketName)
                .filePath(filePath)
                .uploadUrl(uploadUrl)
                .method(UPLOAD_METHOD)
                .expiresInSeconds(SIGNED_UPLOAD_EXPIRES_SECONDS)
                .headers(headers)
                .build();
    }

    @Override
    @Transactional
    public UploadedFileResponse confirmUpload(AuthenticatedPrincipal principal, ConfirmUploadRequest request) {
        ensureStorageConfigured();
        assertUploadAllowed(principal.role(), request.getOwnerType());

        ValidatedFile validatedFile = validateFile(
                request.getOriginalName(),
                request.getMimeType(),
                request.getFileSize(),
                request.getOwnerType()
        );

        UUID teacherId = resolveTeacherId(principal);
        String expectedBucket = resolveBucket(request.getOwnerType());
        if (!expectedBucket.equals(request.getBucketName())) {
            throw ApiException.badRequest("bucketName does not match the configured bucket for this ownerType");
        }

        String normalizedPath = normalizeFilePath(request.getFilePath());
        assertPathOwnership(normalizedPath, request.getOwnerType(), teacherId, principal.userId());

        UploadedFile existing = uploadedFileRepository
                .findByBucketNameAndStoredPath(request.getBucketName(), normalizedPath)
                .orElse(null);
        if (existing != null) {
            if (!existing.getUploadedByUserId().equals(principal.userId())) {
                throw ApiException.conflict("This upload path is already confirmed by another user");
            }
            return toResponse(existing);
        }

        UploadedFile file = new UploadedFile();
        file.setOwnerType(request.getOwnerType());
        file.setBucketName(request.getBucketName());
        file.setStoredPath(normalizedPath);
        file.setOriginalFileName(validatedFile.originalName());
        file.setContentType(validatedFile.mimeType());
        file.setSizeBytes(validatedFile.fileSize());
        file.setTeacherId(teacherId);
        file.setUploadedByUserId(principal.userId());

        return toResponse(uploadedFileRepository.save(file));
    }

    @Override
    @Transactional
    public void delete(AuthenticatedPrincipal principal, UUID fileId) {
        assertSupportedActor(principal.role());

        UploadedFile file = uploadedFileRepository.findByIdAndUploadedByUserId(fileId, principal.userId())
                .orElseThrow(() -> ApiException.notFound("File not found"));

        if (isReferenced(file.getId())) {
            throw ApiException.conflict("File is already attached to homework data and cannot be deleted");
        }

        uploadedFileRepository.delete(file);
    }

    private void assertSupportedActor(UserRole role) {
        if (role != UserRole.TEACHER && role != UserRole.STUDENT) {
            throw ApiException.forbidden("Access denied");
        }
    }

    private void assertUploadAllowed(UserRole role, UploadedFileOwnerType ownerType) {
        assertSupportedActor(role);

        boolean allowed = switch (role) {
            case TEACHER -> ownerType == UploadedFileOwnerType.AVATAR
                    || ownerType == UploadedFileOwnerType.HOMEWORK_ATTACHMENT
                    || ownerType == UploadedFileOwnerType.MESSAGE_ATTACHMENT;
            case STUDENT -> ownerType == UploadedFileOwnerType.AVATAR
                    || ownerType == UploadedFileOwnerType.HOMEWORK_SUBMISSION
                    || ownerType == UploadedFileOwnerType.MESSAGE_ATTACHMENT;
            default -> false;
        };

        if (!allowed) {
            throw ApiException.forbidden("This file ownerType is not allowed for your role");
        }
    }

    private ValidatedFile validateFile(String originalName, String mimeType, Long fileSize, UploadedFileOwnerType ownerType) {
        if (fileSize == null || fileSize <= 0) {
            throw ApiException.badRequest("fileSize must be greater than zero");
        }

        String sanitizedOriginalName = sanitizeOriginalName(originalName);
        String normalizedMimeType = ownerType.normalizeMimeType(mimeType);
        if (!StringUtils.hasText(normalizedMimeType) || !ownerType.supports(normalizedMimeType)) {
            throw ApiException.badRequest("Unsupported file type for " + ownerType.getValue() + ": " + mimeType);
        }

        if (fileSize > ownerType.getMaxBytes()) {
            throw ApiException.badRequest(
                    "File exceeds the size limit for " + ownerType.getValue() + ": max " + ownerType.getMaxBytes() + " bytes"
            );
        }

        String safeFileName = buildSafeFileName(sanitizedOriginalName, normalizedMimeType);
        return new ValidatedFile(sanitizedOriginalName, normalizedMimeType, fileSize, safeFileName);
    }

    private UUID resolveTeacherId(AuthenticatedPrincipal principal) {
        return switch (principal.role()) {
            case TEACHER -> {
                TeacherProfile teacher = teacherService.resolveTeacher(principal.userId());
                yield teacher.getId();
            }
            case STUDENT -> {
                StudentProfile student = accessScopeService.resolveStudentSelf(principal.userId());
                yield student.getTeacher().getId();
            }
            default -> throw ApiException.forbidden("Access denied");
        };
    }

    private String resolveBucket(UploadedFileOwnerType ownerType) {
        if (ownerType == UploadedFileOwnerType.AVATAR && StringUtils.hasText(avatarBucket)) {
            return avatarBucket.trim();
        }
        return defaultBucket.trim();
    }

    private String buildStoragePath(
            UploadedFileOwnerType ownerType,
            UUID teacherId,
            UUID userId,
            String safeFileName
    ) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        return ownerType.getValue()
                + "/" + teacherId
                + "/" + userId
                + "/" + today.getYear()
                + "/" + String.format("%02d", today.getMonthValue())
                + "/" + safeFileName;
    }

    private void assertPathOwnership(String filePath, UploadedFileOwnerType ownerType, UUID teacherId, UUID userId) {
        String prefix = ownerType.getValue() + "/" + teacherId + "/" + userId + "/";
        if (!filePath.startsWith(prefix)) {
            throw ApiException.badRequest("filePath does not belong to the authenticated uploader scope");
        }
        if (filePath.contains("..") || filePath.contains("\\")) {
            throw ApiException.badRequest("filePath is invalid");
        }
    }

    private String normalizeFilePath(String filePath) {
        String normalized = filePath == null ? "" : filePath.trim().replace('\\', '/');
        while (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        if (!StringUtils.hasText(normalized)) {
            throw ApiException.badRequest("filePath is required");
        }
        return normalized;
    }

    private String createSignedUploadUrl(String bucketName, String filePath) {
        try {
            RestClient restClient = restClientBuilder.build();
            URI uri = URI.create(normalizeSupabaseBaseUrl()
                    + "/storage/v1/object/upload/sign/"
                    + encodePathSegment(bucketName)
                    + "/"
                    + encodePath(filePath));

            Map<String, Object> payload = restClient.post()
                    .uri(uri)
                    .headers(this::applySupabaseServiceHeaders)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});

            String relativeUrl = payload == null ? null : firstPresent(
                    payload.get("url"),
                    payload.get("signedUrl")
            );
            String token = payload == null ? null : firstPresent(payload.get("token"));

            if (StringUtils.hasText(relativeUrl)) {
                if (relativeUrl.startsWith("http://") || relativeUrl.startsWith("https://")) {
                    return relativeUrl;
                }
                return normalizeSupabaseBaseUrl() + (relativeUrl.startsWith("/") ? relativeUrl : "/" + relativeUrl);
            }

            if (StringUtils.hasText(token)) {
                return normalizeSupabaseBaseUrl()
                        + "/storage/v1/object/upload/sign/"
                        + encodePathSegment(bucketName)
                        + "/"
                        + encodePath(filePath)
                        + "?token="
                        + URLEncoder.encode(token, StandardCharsets.UTF_8);
            }
        } catch (RestClientException ex) {
            throw serviceUnavailable("Could not create a signed upload URL");
        }

        throw serviceUnavailable("Supabase did not return a usable upload target");
    }

    private void applySupabaseServiceHeaders(HttpHeaders headers) {
        headers.set("apikey", supabaseServiceRoleKey);
        headers.setBearerAuth(supabaseServiceRoleKey);
    }

    private boolean isReferenced(UUID fileId) {
        return homeworkAttachmentRepository.countByFileId(fileId) > 0
                || homeworkSubmissionFileRepository.countByFileId(fileId) > 0
                || messageAttachmentRepository.countByFileId(fileId) > 0;
    }

    private UploadedFileResponse toResponse(UploadedFile file) {
        return UploadedFileResponse.builder()
                .id(file.getId().toString())
                .ownerType(file.getOwnerType() != null ? file.getOwnerType().getValue() : null)
                .bucketName(file.getBucketName())
                .filePath(file.getStoredPath())
                .originalName(file.getOriginalFileName())
                .mimeType(file.getContentType())
                .fileSize(file.getSizeBytes() != null ? file.getSizeBytes() : 0L)
                .createdAt(file.getCreatedAt())
                .build();
    }

    private void ensureStorageConfigured() {
        if (!StringUtils.hasText(supabaseUrl) || !StringUtils.hasText(supabaseServiceRoleKey) || !StringUtils.hasText(defaultBucket)) {
            throw serviceUnavailable("File uploads are not configured on the backend");
        }
    }

    private ApiException serviceUnavailable(String message) {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_UNAVAILABLE", message);
    }

    private String normalizeSupabaseBaseUrl() {
        return supabaseUrl.endsWith("/") ? supabaseUrl.substring(0, supabaseUrl.length() - 1) : supabaseUrl;
    }

    private String sanitizeOriginalName(String originalName) {
        String safe = originalName == null ? "" : originalName.trim().replace('\\', '/');
        int slashIndex = safe.lastIndexOf('/');
        if (slashIndex >= 0) {
            safe = safe.substring(slashIndex + 1);
        }
        if (!StringUtils.hasText(safe)) {
            throw ApiException.badRequest("originalName is required");
        }
        return safe.length() > 500 ? safe.substring(0, 500) : safe;
    }

    private String buildSafeFileName(String originalName, String mimeType) {
        String extension = defaultExtensionForMimeType(mimeType);
        String baseName = originalName;
        int dotIndex = originalName.lastIndexOf('.');
        if (dotIndex > 0) {
            baseName = originalName.substring(0, dotIndex);
        }

        String slug = baseName.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-+|-+$)", "");
        if (!StringUtils.hasText(slug)) {
            slug = "file";
        }
        if (slug.length() > 80) {
            slug = slug.substring(0, 80);
        }

        return UUID.randomUUID() + "-" + slug + extension;
    }

    private String defaultExtensionForMimeType(String mimeType) {
        return switch (mimeType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            case "application/pdf" -> ".pdf";
            case "application/msword" -> ".doc";
            case "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> ".docx";
            default -> throw ApiException.badRequest("Unsupported file type: " + mimeType);
        };
    }

    private String encodePath(String path) {
        String[] segments = path.split("/");
        StringBuilder encoded = new StringBuilder();
        for (int i = 0; i < segments.length; i++) {
            if (i > 0) encoded.append('/');
            encoded.append(encodePathSegment(segments[i]));
        }
        return encoded.toString();
    }

    private String encodePathSegment(String segment) {
        return URLEncoder.encode(segment, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private String firstPresent(Object... values) {
        for (Object value : values) {
            if (value instanceof String text && StringUtils.hasText(text)) {
                return text;
            }
        }
        return null;
    }

    private record ValidatedFile(String originalName, String mimeType, long fileSize, String safeFileName) {
    }
}
