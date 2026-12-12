package com.angular4spring;

import com.angular4spring.exceptions.InvalidFileException;
import com.angular4spring.service.FileSystemStorageService;
import com.angular4spring.storage.StorageProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FileSystemStorageServiceTests {

    @TempDir
    Path temporaryDirectory;

    private FileSystemStorageService service;

    @BeforeEach
    void setUp() {
        StorageProperties properties = new StorageProperties();
        properties.setLocation(temporaryDirectory.toString());
        service = new FileSystemStorageService(properties);
        service.init();
    }

    @Test
    void storesAndLoadsFile() throws Exception {
        MockMultipartFile upload = new MockMultipartFile(
                "file", "hello.txt", MediaType.TEXT_PLAIN_VALUE, "Hello World".getBytes());

        assertThat(service.store(upload)).isEqualTo("hello.txt");
        assertThat(Files.readString(service.load("hello.txt"))).isEqualTo("Hello World");
        assertThat(service.loadAsResource("hello.txt").isReadable()).isTrue();
    }

    @Test
    void rejectsEmptyFiles() {
        MockMultipartFile upload = new MockMultipartFile("file", "empty.txt", "text/plain", new byte[0]);
        assertThrows(InvalidFileException.class, () -> service.store(upload));
    }

    @Test
    void rejectsPathsOutsideTheUploadDirectory() {
        MockMultipartFile upload = new MockMultipartFile(
                "file", "../outside.txt", MediaType.TEXT_PLAIN_VALUE, "unsafe".getBytes());
        assertThrows(InvalidFileException.class, () -> service.store(upload));
        assertThrows(InvalidFileException.class, () -> service.load("../outside.txt"));
    }
}
