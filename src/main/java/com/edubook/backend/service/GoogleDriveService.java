package com.edubook.backend.service;

import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.DriveScopes;
import com.google.api.services.drive.model.File;
import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.GoogleCredentials;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.GeneralSecurityException;
import java.util.List;

@Slf4j
@Service
public class GoogleDriveService {

    private static final String APPLICATION_NAME = "EduBook";
    private static final List<String> SCOPES = List.of(DriveScopes.DRIVE_READONLY);

    @Value("${google.drive.credentials.path}")
    private String credentialsPath;

    private Drive driveClient;

    @PostConstruct
    public void init() {
        try {
            GoogleCredentials credentials = GoogleCredentials
                    .fromStream(new FileInputStream(credentialsPath))
                    .createScoped(SCOPES);

            driveClient = new Drive.Builder(
                    GoogleNetHttpTransport.newTrustedTransport(),
                    GsonFactory.getDefaultInstance(),
                    new HttpCredentialsAdapter(credentials))
                    .setApplicationName(APPLICATION_NAME)
                    .build();

            log.info("Google Drive service initialized");
        } catch (IOException | GeneralSecurityException e) {
            log.error("Failed to initialize Google Drive service: {}", e.getMessage());
            throw new IllegalStateException("Google Drive initialization failed", e);
        }
    }

    /**
     * Returns a raw InputStream of the file. The caller is responsible for
     * closing the stream (and the underlying HTTP connection).
     */
    public InputStream downloadFile(String driveFileId) throws IOException {
        return driveClient.files()
                .get(driveFileId)
                .executeMediaAsInputStream();
    }

    public DriveFileMetadata getFileMetadata(String driveFileId) throws IOException {
        File file = driveClient.files()
                .get(driveFileId)
                .setFields("id,name,size,mimeType")
                .execute();

        return new DriveFileMetadata(
                file.getName(),
                file.getSize() != null ? file.getSize() : 0L,
                file.getMimeType()
        );
    }

    public record DriveFileMetadata(String name, long sizeBytes, String mimeType) {}
}
