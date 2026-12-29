package com.civicpulse.service;

import com.civicpulse.exception.BadRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileStorageServiceTest {
    @TempDir Path dir;

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};

    @Test
    void storesValidPng() throws Exception {
        var svc = new FileStorageService(dir.toString(), 5_000_000);
        var stored = svc.store(new MockMultipartFile("images", "a.png", "image/png", PNG), "complaints/1");
        assertThat(stored.url()).startsWith("/uploads/complaints/1/").endsWith(".png");
        assertThat(Files.list(dir.resolve("complaints/1"))).hasSize(1);
    }

    @Test
    void rejectsWrongTypeFakeContentAndTooLarge() throws Exception {
        var svc = new FileStorageService(dir.toString(), 10);
        assertThatThrownBy(() -> svc.validate(new MockMultipartFile("f", "a.pdf", "application/pdf", PNG)))
                .isInstanceOf(BadRequestException.class);
        var svc2 = new FileStorageService(dir.toString(), 5_000_000);
        assertThatThrownBy(() -> svc2.validate(new MockMultipartFile("f", "a.png", "image/png", "not an image".getBytes())))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("does not match");
        assertThatThrownBy(() -> svc.validate(new MockMultipartFile("f", "a.png", "image/png", new byte[100])))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("5 MB");
    }
}
