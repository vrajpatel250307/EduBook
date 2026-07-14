package com.edubook.edubook_backend.service;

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
    private static final List<String> SCOPES = List.of(DriveScopes.DRIVE_FILE);

    @Value("${google.drive.credentials.path}")
    private String credentialsPath;

    private Drive driveClient;

    @PostConstruct
    public void init() {
        try {
            java.io.File file = new java.io.File(credentialsPath);
            if (!file.exists()) {
                log.warn("Google Drive credentials file not found at: {}. Drive features will fail.", credentialsPath);
                return;
            }
            GoogleCredentials credentials = GoogleCredentials
                    .fromStream(new FileInputStream(credentialsPath))
                    .createScoped(SCOPES);

            driveClient = new Drive.Builder(
                    GoogleNetHttpTransport.newTrustedTransport(),
                    GsonFactory.getDefaultInstance(),
                    new HttpCredentialsAdapter(credentials))
                    .setApplicationName(APPLICATION_NAME)
                    .build();

            log.info("Google Drive service initialized with DRIVE_FILE scope");
        } catch (IOException | GeneralSecurityException e) {
            log.error("Failed to initialize Google Drive service: {}", e.getMessage());
        }
    }

    /**
     * Uploads a file to Google Drive and returns the file ID.
     */
    public String uploadFile(String name, String contentType, InputStream inputStream) throws IOException {
        if (driveClient == null) throw new IOException("Google Drive client not initialized");

        File fileMetadata = new File();
        fileMetadata.setName(name);

        com.google.api.client.http.InputStreamContent mediaContent =
                new com.google.api.client.http.InputStreamContent(contentType, inputStream);

        File file = driveClient.files().create(fileMetadata, mediaContent)
                .setFields("id")
                .execute();

        // Make the file publicly readable so the Android app can stream it without a token
        // (Optional: depending on your security preference)
        try {
            com.google.api.services.drive.model.Permission publicPermission = new com.google.api.services.drive.model.Permission()
                    .setType("anyone")
                    .setRole("reader");
            driveClient.permissions().create(file.getId(), publicPermission).execute();
        } catch (IOException e) {
            log.warn("Could not make file {} public: {}", file.getId(), e.getMessage());
        }

        return file.getId();
    }

    public DriveFileMetadata getFileMetadata(String driveFileId) throws IOException {
        if (driveClient == null) throw new IOException("Google Drive client not initialized");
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
