package com.pse.sob.materialrequest.material;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
class MaterialImageController {
    private final MaterialImageService images;

    MaterialImageController(MaterialImageService images) { this.images = images; }

    @GetMapping("/materials/{id}/image")
    ResponseEntity<byte[]> readActive(@PathVariable long id) { return response(images.read(id, true)); }

    @GetMapping("/admin/materials/{id}/image")
    ResponseEntity<byte[]> readAdmin(@PathVariable long id) { return response(images.read(id, false)); }

    @PostMapping(value = "/admin/materials/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void replace(@PathVariable long id, @RequestParam("image") MultipartFile image) { images.replace(id, image); }

    @DeleteMapping("/admin/materials/{id}/image")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(@PathVariable long id) { images.remove(id); }

    private ResponseEntity<byte[]> response(MaterialImageService.ImageData image) {
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(image.mediaType()))
                .cacheControl(CacheControl.noStore()).body(image.bytes());
    }
}
