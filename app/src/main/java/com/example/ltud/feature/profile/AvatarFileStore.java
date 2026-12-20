package com.example.ltud.feature.profile;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Pure Java file storage helper managing staging, atomic promotion, and cleanup of avatar files.
 */
final class AvatarFileStore {
    private static final String AVATAR_DIR = "profile";
    private static final String STAGING_PREFIX = "avatar_staging_";
    private static final String COMMITTED_PREFIX = "avatar_";
    private static final String FILE_EXTENSION = ".jpg";
    private static final int IO_BUFFER_SIZE = 8192;

    private static final AtomicLong FILE_SEQUENCE = new AtomicLong();

    @NonNull
    private final File cacheRootDir;
    @NonNull
    private final File filesRootDir;

    AvatarFileStore(@NonNull File cacheRootDir, @NonNull File filesRootDir) {
        this.cacheRootDir = Objects.requireNonNull(cacheRootDir, "cacheRootDir");
        this.filesRootDir = Objects.requireNonNull(filesRootDir, "filesRootDir");
    }

    @Nullable
    File createStagingFile() {
        File stagingDir = ensureSubDirectory(cacheRootDir);
        if (stagingDir == null) {
            return null;
        }
        return new File(stagingDir, uniqueName(STAGING_PREFIX));
    }

    @Nullable
    String promoteStagingToCommitted(
            @NonNull String stagedPath,
            @Nullable String previousCommittedPath
    ) {
        Objects.requireNonNull(stagedPath, "stagedPath");
        File stagedFile = new File(stagedPath);
        if (!stagedFile.exists() || !stagedFile.isFile()) {
            return null;
        }

        File profileDir = ensureSubDirectory(filesRootDir);
        if (profileDir == null) {
            return null;
        }

        File committedFile = new File(profileDir, uniqueName(COMMITTED_PREFIX));
        if (!copyFile(stagedFile, committedFile)) {
            deleteIfExists(committedFile);
            return null;
        }

        deleteIfExists(stagedFile);
        String committedPath = committedFile.getAbsolutePath();
        if (previousCommittedPath != null
                && !previousCommittedPath.trim().isEmpty()
                && !previousCommittedPath.equals(committedPath)) {
            deleteIfExists(new File(previousCommittedPath));
        }
        return committedPath;
    }

    void deleteIfExists(@Nullable String path) {
        if (path == null || path.trim().isEmpty()) {
            return;
        }
        deleteIfExists(new File(path));
    }

    void deleteIfExists(@NonNull File file) {
        Objects.requireNonNull(file, "file");
        if (file.exists()) {
            // Best-effort cleanup of stale avatar files; failure does not affect active state.
            file.delete();
        }
    }

    @Nullable
    private static File ensureSubDirectory(@NonNull File rootDir) {
        File subDir = new File(rootDir, AVATAR_DIR);
        if (!subDir.exists() && !subDir.mkdirs()) {
            return null;
        }
        return subDir;
    }

    @NonNull
    private static String uniqueName(@NonNull String prefix) {
        return prefix + System.currentTimeMillis() + "_" + FILE_SEQUENCE.incrementAndGet() + FILE_EXTENSION;
    }

    private static boolean copyFile(@NonNull File source, @NonNull File destination) {
        byte[] buffer = new byte[IO_BUFFER_SIZE];
        try (InputStream in = new FileInputStream(source);
             FileOutputStream out = new FileOutputStream(destination)) {
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
            }
            out.flush();
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}
