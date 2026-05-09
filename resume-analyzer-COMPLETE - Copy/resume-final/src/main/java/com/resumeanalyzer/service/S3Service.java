package com.resumeanalyzer.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.util.UUID;

@Service
@Slf4j
public class S3Service {

    @Value("${aws.s3.bucket-name}")
    private String bucketName;

    @Value("${aws.region}")
    private String region;

    @Value("${aws.access-key-id:}")
    private String accessKeyId;

    @Value("${aws.secret-access-key:}")
    private String secretAccessKey;

    @Value("${aws.s3.endpoint:}")
    private String endpoint;

    @Value("${aws.s3.path-style-access:false}")
    private boolean pathStyleAccess;

    private S3Client getS3Client() {
        var builder = S3Client.builder()
                .region(Region.of(region))
                .credentialsProvider(getCredentialsProvider())
                .serviceConfiguration(getS3Configuration());

        if (!endpoint.isBlank()) {
            builder.endpointOverride(URI.create(endpoint));
        }

        return builder.build();
    }

    private S3Presigner getS3Presigner() {
        var builder = S3Presigner.builder()
                .region(Region.of(region))
                .credentialsProvider(getCredentialsProvider())
                .serviceConfiguration(getS3Configuration());

        if (!endpoint.isBlank()) {
            builder.endpointOverride(URI.create(endpoint));
        }

        return builder.build();
    }

    private AwsCredentialsProvider getCredentialsProvider() {
        if (!accessKeyId.isBlank() && !secretAccessKey.isBlank()) {
            return StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(accessKeyId, secretAccessKey)
            );
        }
        return DefaultCredentialsProvider.create();
    }

    private S3Configuration getS3Configuration() {
        return S3Configuration.builder()
                .pathStyleAccessEnabled(pathStyleAccess)
                .build();
    }

    public String uploadResume(MultipartFile file, String username) throws IOException {
        String key = "resumes/" + username + "/" + UUID.randomUUID() + "_" + file.getOriginalFilename();

        try {
            S3Client s3 = getS3Client();
            ensureBucketExists(s3);
            s3.putObject(
                    PutObjectRequest.builder()
                            .bucket(bucketName)
                            .key(key)
                            .contentType(file.getContentType())
                            .build(),
                    RequestBody.fromBytes(file.getBytes())
            );
        } catch (S3Exception ex) {
            log.error("S3 upload failed for bucket {}", bucketName, ex);
            throw new IllegalStateException(buildS3ErrorMessage(ex), ex);
        }

        log.info("Uploaded resume to S3: {}", key);
        return key;
    }

    public String generatePresignedUrl(String s3Key) {
        try (S3Presigner presigner = getS3Presigner()) {

            GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                    .signatureDuration(Duration.ofHours(1))
                    .getObjectRequest(req -> req.bucket(bucketName).key(s3Key))
                    .build();

            return presigner.presignGetObject(presignRequest).url().toString();
        } catch (S3Exception ex) {
            log.error("Failed to create presigned URL for bucket {}", bucketName, ex);
            throw new IllegalStateException(buildS3ErrorMessage(ex), ex);
        }
    }

    public void deleteResume(String s3Key) {
        S3Client s3 = getS3Client();
        s3.deleteObject(DeleteObjectRequest.builder()
                .bucket(bucketName)
                .key(s3Key)
                .build());
        log.info("Deleted resume from S3: {}", s3Key);
    }

    public byte[] downloadResume(String s3Key) {
        S3Client s3 = getS3Client();
        return s3.getObjectAsBytes(GetObjectRequest.builder()
                .bucket(bucketName)
                .key(s3Key)
                .build()).asByteArray();
    }

    private void ensureBucketExists(S3Client s3) {
        try {
            s3.headBucket(HeadBucketRequest.builder().bucket(bucketName).build());
        } catch (S3Exception ex) {
            if (!isMissingBucket(ex)) {
                throw ex;
            }

            log.info("S3 bucket {} not found. Attempting to create it in region {}.", bucketName, region);

            CreateBucketRequest.Builder request = CreateBucketRequest.builder()
                    .bucket(bucketName);

            if (!"us-east-1".equals(region)) {
                request.createBucketConfiguration(
                        CreateBucketConfiguration.builder()
                                .locationConstraint(BucketLocationConstraint.fromValue(region))
                                .build()
                );
            }

            try {
                s3.createBucket(request.build());
                log.info("Created S3 bucket {} in region {}", bucketName, region);
            } catch (S3Exception createEx) {
                String code = createEx.awsErrorDetails() != null ? createEx.awsErrorDetails().errorCode() : "";
                if (!"BucketAlreadyOwnedByYou".equals(code)) {
                    throw createEx;
                }
            }
        }
    }

    private boolean isMissingBucket(S3Exception ex) {
        String errorCode = ex.awsErrorDetails() != null ? ex.awsErrorDetails().errorCode() : "";
        return "NoSuchBucket".equals(errorCode)
                || "NotFound".equals(errorCode)
                || ex.statusCode() == 404;
    }

    private String buildS3ErrorMessage(S3Exception ex) {
        String errorCode = ex.awsErrorDetails() != null ? ex.awsErrorDetails().errorCode() : "";

        if ("NoSuchBucket".equals(errorCode) || ex.statusCode() == 404) {
            return "S3 bucket '" + bucketName + "' was not found in region '" + region + "'. Create the bucket or update aws.s3.bucket-name.";
        }

        if ("AuthorizationHeaderMalformed".equals(errorCode)
                || "PermanentRedirect".equals(errorCode)
                || "IllegalLocationConstraintException".equals(errorCode)
                || ex.statusCode() == 301) {
            return "Bucket '" + bucketName + "' is not in region '" + region + "'. Check aws.region and the bucket region in AWS S3.";
        }

        if ("InvalidAccessKeyId".equals(errorCode)
                || "SignatureDoesNotMatch".equals(errorCode)
                || "AccessDenied".equals(errorCode)
                || ex.statusCode() == 403) {
            return "AWS credentials are invalid or do not have access to bucket '" + bucketName + "'. Check aws.access-key-id, aws.secret-access-key, IAM S3 permissions, bucket permissions, and region.";
        }

        return "S3 upload failed: " + ex.getMessage();
    }
}
