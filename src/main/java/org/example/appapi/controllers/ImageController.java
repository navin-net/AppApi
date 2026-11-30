package org.example.appapi.controllers;


import org.example.appapi.services.ImageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("api/v1/images")
public class ImageController {

    private  final ImageService imageService;
    @Autowired
    public ImageController(ImageService imageService) {
        this.imageService = imageService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, String>> uploadImage(@RequestParam("file") MultipartFile file) {
        String key = imageService.uploadImage(file);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of(
                        "message", "Image uploaded successfully",
                        "key", key
                ));
    }

    @DeleteMapping
    public ResponseEntity<Map<String, String>> deleteImage(
            @RequestParam String key
    ) {
        imageService.deleteImage(key);

        return ResponseEntity.ok(
                Map.of("message", "Image deleted successfully")
        );
    }



}
