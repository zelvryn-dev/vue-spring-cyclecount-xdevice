package com.zelvryn.cyclecount.controller;

import com.zelvryn.cyclecount.dto.DamagePhotoResponse;
import com.zelvryn.cyclecount.service.DamagePhotoService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/counts/{id}/photos")
public class DamagePhotoController {

    private final DamagePhotoService photoService;

    public DamagePhotoController(DamagePhotoService photoService) {
        this.photoService = photoService;
    }

    @GetMapping
    public List<DamagePhotoResponse> listPhotos(@PathVariable long id) {
        return photoService.listPhotos(id);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DamagePhotoResponse uploadPhoto(
            @PathVariable long id,
            @RequestParam("file") MultipartFile file,
            @RequestParam(name = "damageNote", required = false) String damageNote,
            @RequestParam(name = "uploadedBy", required = false) String uploadedBy
    ) {
        return photoService.uploadPhoto(id, file, damageNote, uploadedBy);
    }
}
