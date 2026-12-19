package com.expenses.expensetracker.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class FileControllerTest {

    @TempDir
    Path tempDir;

    private FileController controller;
    private Path uploadDir;

    @BeforeEach
    void setUp() throws Exception {
        controller = new FileController();
        uploadDir = Files.createDirectory(tempDir.resolve("receipts"));
        ReflectionTestUtils.setField(controller, "uploadDir", uploadDir.toString());
    }

    @Test
    void downloadsAFileInsideTheReceiptDirectory() throws Exception {
        Path receipt = Files.writeString(uploadDir.resolve("receipt.txt"), "receipt content");

        var response = controller.downloadFile("receipt.txt");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(receipt.toUri(), response.getBody().getURI());
    }

    @Test
    void rejectsPathTraversalOutsideTheReceiptDirectory() throws Exception {
        Path secret = Files.writeString(tempDir.resolve("secret.txt"), "private");

        var response = controller.downloadFile("../secret.txt");

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void returnsNotFoundForMissingFiles() {
        var response = controller.downloadFile("missing.txt");

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void doesNotServeSymbolicLinks() throws Exception {
        Path outsideFile = Files.writeString(tempDir.resolve("outside.txt"), "private");
        Path link = uploadDir.resolve("linked-receipt.txt");

        try {
            Files.createSymbolicLink(link, outsideFile);
        } catch (UnsupportedOperationException | SecurityException e) {
            return;
        } catch (java.io.IOException e) {
            // Some filesystems do not permit creating symbolic links.
            return;
        }

        var response = controller.downloadFile("linked-receipt.txt");

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }
}
