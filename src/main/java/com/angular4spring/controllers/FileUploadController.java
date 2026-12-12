package com.angular4spring.controllers;

import com.angular4spring.exceptions.StorageFileNotFoundException;
import com.angular4spring.service.StorageService;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

@RestController
@RequestMapping("/api/files")
public class FileUploadController {

    private final StorageService storageService;

    public FileUploadController(StorageService storageService) {
        this.storageService = storageService;
    }

    @GetMapping
    public List<FileResource> listUploadedFiles() {
        try (Stream<Path> paths = storageService.loadAll()) {
            return paths
                    .map(path -> fileResource(path.getFileName().toString()))
                    .sorted((first, second) -> first.name().compareToIgnoreCase(second.name()))
                    .toList();
        }
    }

    @GetMapping("/{filename:.+}")
    public ResponseEntity<Resource> serveFile(@PathVariable String filename) {
        Resource file = storageService.loadAsResource(filename);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(file.getFilename(), StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(file);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FileResource> handleFileUpload(@RequestParam("file") MultipartFile file) {
        FileResource resource = fileResource(storageService.store(file));
        return ResponseEntity.status(HttpStatus.CREATED).body(resource);
    }

    private FileResource fileResource(String name) {
        return new FileResource(name, "/api/files/" + UriUtils.encodePathSegment(name, StandardCharsets.UTF_8));
    }

}
