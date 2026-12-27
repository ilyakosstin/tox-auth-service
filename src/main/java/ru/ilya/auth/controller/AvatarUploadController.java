package ru.ilya.auth.controller;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import ru.ilya.auth.entity.Account;
import ru.ilya.auth.entity.AccountAvatar;
import ru.ilya.auth.entity.dto.AccountMapper;
import ru.ilya.auth.util.ToxUser;
import ru.ilya.auth.util.validation.AvatarFile;

import javax.imageio.ImageIO;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.UUID;

@RestController
@Validated
public class AvatarUploadController {
    private final EntityManager entities;

    public AvatarUploadController(EntityManager entities) {
        this.entities = entities;
    }

    @Transactional
    @PostMapping(value = "/api/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> upload(@RequestParam("avatar") @AvatarFile MultipartFile avatar,
                                    ToxUser user) throws IOException {
        java.awt.image.BufferedImage image;
        try (var input = avatar.getInputStream()) {
            image = ImageIO.read(input);
        }
        if (image == null) return ResponseEntity.badRequest().build();

        // Store a normalized raster and serve it with a fixed media type.
        var data = new ByteArrayOutputStream();
        ImageIO.write(image, "png", data);
        Account account = entities.find(Account.class, user.getUserId(), LockModeType.PESSIMISTIC_WRITE);
        AccountAvatar stored = entities.find(AccountAvatar.class, account.getId());
        if (stored == null) {
            entities.persist(new AccountAvatar(account, data.toByteArray(), "image/png"));
        } else {
            stored.replace(data.toByteArray(), "image/png");
        }
        account.setAvatarVersion(UUID.randomUUID());
        return ResponseEntity.ok(AccountMapper.toPrivate(account));
    }

    @GetMapping("/api/account/{id}/avatar")
    public ResponseEntity<byte[]> get(@PathVariable UUID id) {
        AccountAvatar avatar = entities.find(AccountAvatar.class, id);
        if (avatar == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(avatar.getContentType()))
                .header("X-Content-Type-Options", "nosniff")
                .cacheControl(CacheControl.noCache())
                .eTag("\"" + avatar.getAccount().getAvatarVersion() + "\"")
                .body(avatar.getData());
    }
}
