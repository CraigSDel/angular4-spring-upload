package com.angular4spring;

import com.angular4spring.exceptions.InvalidFileException;
import com.angular4spring.exceptions.StorageFileNotFoundException;
import com.angular4spring.controllers.ApiExceptionHandler;
import com.angular4spring.service.StorageService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.nio.file.Path;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class FileUploadIntegrationTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ApiExceptionHandler exceptionHandler;

    @MockitoBean
    private StorageService storageService;

    @Test
    void servesTheBuiltAngularApplicationAtTheRoot() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("index.html"));
        mvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/html"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("<app-root>")));
    }

    @Test
    void uploadsFileAndReturnsResourceMetadata() throws Exception {
        given(storageService.store(any())).willReturn("hello.txt");
        MockMultipartFile upload = new MockMultipartFile(
                "file", "hello.txt", "text/plain", "Hello Spring".getBytes());

        mvc.perform(multipart("/api/files").file(upload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("hello.txt"))
                .andExpect(jsonPath("$.downloadUrl").value("/api/files/hello.txt"));

        then(storageService).should().store(any());
    }

    @Test
    void listsFilesAsResourceMetadata() throws Exception {
        given(storageService.loadAll())
                .willReturn(Stream.of(Path.of("second.txt"), Path.of("first.txt")));

        mvc.perform(get("/api/files"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$[0].name").value("first.txt"))
                .andExpect(jsonPath("$[0].downloadUrl").value("/api/files/first.txt"))
                .andExpect(jsonPath("$[1].name").value("second.txt"));
    }

    @Test
    void downloadsFileAsAttachment() throws Exception {
        given(storageService.loadAsResource("testupload.txt"))
                .willReturn(new ByteArrayResource("Spring Framework".getBytes()) {
                    @Override
                    public String getFilename() {
                        return "testupload.txt";
                    }
                });

        mvc.perform(get("/api/files/testupload.txt"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        org.hamcrest.Matchers.containsString("filename=\"testupload.txt\"")))
                .andExpect(content().string("Spring Framework"));
    }

    @Test
    void returnsNotFoundForMissingFile() throws Exception {
        given(storageService.loadAsResource("missing.txt"))
                .willThrow(new StorageFileNotFoundException("Could not read file: missing.txt"));

        mvc.perform(get("/api/files/missing.txt"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Could not read file: missing.txt"));
    }

    @Test
    void returnsBadRequestForInvalidFile() throws Exception {
        given(storageService.store(any())).willThrow(new InvalidFileException("Empty files cannot be uploaded."));
        MockMultipartFile upload = new MockMultipartFile("file", "empty.txt", "text/plain", new byte[0]);

        mvc.perform(multipart("/api/files").file(upload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Empty files cannot be uploaded."));
    }

    @Test
    void mapsOversizedFilesToPayloadTooLargeProblemDetails() {
        ResponseEntity<ProblemDetail> response = exceptionHandler.handleOversizedFile(
                new MaxUploadSizeExceededException(128 * 1024L));

        org.assertj.core.api.Assertions.assertThat(response.getStatusCode().value()).isEqualTo(413);
        org.assertj.core.api.Assertions.assertThat(response.getBody().getDetail())
                .isEqualTo("The selected file exceeds the 128 KB upload limit.");
    }
}
