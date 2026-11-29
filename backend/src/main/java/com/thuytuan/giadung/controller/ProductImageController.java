package com.thuytuan.giadung.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@RestController
public class ProductImageController {
    private static final long MAX_BYTES = 5 * 1024 * 1024;
    private static final long MAX_PIXELS = 16_000_000;
    private final Path directory;

    public ProductImageController(@Value("${app.product-images.directory:uploads/product-images}") String directory) {
        this.directory = Path.of(directory).toAbsolutePath().normalize();
    }

    @PostMapping(value = "/api/san-pham/anh", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> upload(@RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) throw invalidImage();
        if (file.getSize() > MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Ảnh tối đa 5 MB");
        }

        String extension = imageExtension(file);
        String name = UUID.randomUUID() + "." + extension;
        Files.createDirectories(directory);
        file.transferTo(directory.resolve(name));
        return Map.of("url", "/product-images/" + name);
    }

    @GetMapping("/product-images/{name}")
    public ResponseEntity<Resource> image(@PathVariable String name) {
        if (!name.matches("[a-f0-9-]{36}\\.(jpg|png)")) {
            return ResponseEntity.notFound().build();
        }
        Path path = directory.resolve(name);
        if (!Files.isRegularFile(path)) return ResponseEntity.notFound().build();

        MediaType type = name.endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok().contentType(type)
            .header("X-Content-Type-Options", "nosniff")
            .body(new FileSystemResource(path));
    }

    private String imageExtension(MultipartFile file) {
        try (var stream = new MemoryCacheImageInputStream(file.getInputStream())) {
            var readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw invalidImage();
            var reader = readers.next();
            try {
                String extension = switch (reader.getFormatName().toLowerCase(Locale.ROOT)) {
                    case "jpeg" -> "jpg";
                    case "png" -> "png";
                    default -> throw invalidImage();
                };
                reader.setInput(stream, true, true);
                if ((long) reader.getWidth(0) * reader.getHeight(0) > MAX_PIXELS) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ảnh tối đa 16 triệu điểm ảnh");
                }
                if (reader.read(0) == null) throw invalidImage();
                return extension;
            } finally {
                reader.dispose();
            }
        } catch (IOException exception) {
            throw invalidImage();
        }
    }

    private ResponseStatusException invalidImage() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Hãy chọn tệp JPG hoặc PNG hợp lệ");
    }
}
