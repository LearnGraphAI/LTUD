package com.example.ltud.feature.profile;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class AvatarFileStoreTest {

    @Rule
    public final TemporaryFolder tempFolder = new TemporaryFolder();

    @Test
    public void createStagingFile_generatesUniqueNamesAcrossRapidCalls() throws IOException {
        AvatarFileStore store = new AvatarFileStore(
                tempFolder.newFolder("cache"),
                tempFolder.newFolder("files")
        );

        File first = store.createStagingFile();
        File second = store.createStagingFile();

        assertNotNull(first);
        assertNotNull(second);
        assertNotEquals(first.getAbsolutePath(), second.getAbsolutePath());
        assertTrue(first.getParentFile().exists());
    }

    @Test
    public void promoteStagingToCommitted_copiesDeletesStagedAndPreviousCommitted() throws IOException {
        File cacheDir = tempFolder.newFolder("cache");
        File filesDir = tempFolder.newFolder("files");
        AvatarFileStore store = new AvatarFileStore(cacheDir, filesDir);

        File previousCommitted = new File(filesDir, "old_avatar.jpg");
        writeBytes(previousCommitted, "old-bytes");

        File stagedFile = store.createStagingFile();
        assertNotNull(stagedFile);
        byte[] expectedBytes = "new-avatar-content".getBytes(StandardCharsets.UTF_8);
        try (FileOutputStream out = new FileOutputStream(stagedFile)) {
            out.write(expectedBytes);
        }

        String committedPath = store.promoteStagingToCommitted(
                stagedFile.getAbsolutePath(),
                previousCommitted.getAbsolutePath()
        );

        assertNotNull(committedPath);
        File committedFile = new File(committedPath);
        assertTrue(committedFile.exists());
        assertArrayEquals(expectedBytes, Files.readAllBytes(committedFile.toPath()));
        assertFalse(stagedFile.exists());
        assertFalse(previousCommitted.exists());
    }

    @Test
    public void promoteStagingToCommitted_handlesNullAndMissingPreviousFile() throws IOException {
        AvatarFileStore store = new AvatarFileStore(
                tempFolder.newFolder("cache"),
                tempFolder.newFolder("files")
        );
        File stagedFile = store.createStagingFile();
        assertNotNull(stagedFile);
        writeBytes(stagedFile, "avatar-bytes");

        String committedWithNullPrev =
                store.promoteStagingToCommitted(stagedFile.getAbsolutePath(), null);
        assertNotNull(committedWithNullPrev);
        assertTrue(new File(committedWithNullPrev).exists());

        File secondStaged = store.createStagingFile();
        assertNotNull(secondStaged);
        writeBytes(secondStaged, "avatar-bytes-2");
        String missingPrevPath = new File(tempFolder.getRoot(), "does-not-exist.jpg").getAbsolutePath();
        String committedWithMissingPrev =
                store.promoteStagingToCommitted(secondStaged.getAbsolutePath(), missingPrevPath);
        assertNotNull(committedWithMissingPrev);
        assertTrue(new File(committedWithMissingPrev).exists());
    }

    @Test
    public void promoteStagingToCommitted_returnsNullWhenStagedFileMissing() throws IOException {
        AvatarFileStore store = new AvatarFileStore(
                tempFolder.newFolder("cache"),
                tempFolder.newFolder("files")
        );
        String missingPath = new File(tempFolder.getRoot(), "missing.jpg").getAbsolutePath();

        assertNull(store.promoteStagingToCommitted(missingPath, null));
    }

    @Test
    public void deleteIfExists_handlesNullBlankMissingAndExistingFiles() throws IOException {
        AvatarFileStore store = new AvatarFileStore(
                tempFolder.newFolder("cache"),
                tempFolder.newFolder("files")
        );
        File existing = tempFolder.newFile("temp.jpg");
        assertTrue(existing.exists());

        store.deleteIfExists((String) null);
        store.deleteIfExists("   ");
        store.deleteIfExists(new File(tempFolder.getRoot(), "absent.jpg").getAbsolutePath());
        store.deleteIfExists(existing.getAbsolutePath());

        assertFalse(existing.exists());
    }

    private static void writeBytes(File file, String content) throws IOException {
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(content.getBytes(StandardCharsets.UTF_8));
        }
    }
}
