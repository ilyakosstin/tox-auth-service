package ru.ilya.auth.util.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.stream.ImageInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;


public class AvatarFileValidator implements ConstraintValidator<AvatarFile, MultipartFile> {

    private final int minSide;
    private final int maxSide;
    private final long maxSizeMB;
    private final List<String> allowedMediaTypes;

    public AvatarFileValidator(
            @Value("${app.avatar.side.min}") int minSide,
            @Value("${app.avatar.side.max}") int maxSide,
            @Value("${app.avatar.maxSizeMB}") long maxSizeMB,
            @Value("${app.avatar.allowedMediaTypes}") List<String> allowedMediaTypes
    ) {
        this.minSide = minSide;
        this.maxSide = maxSide;
        this.maxSizeMB = maxSizeMB;
        this.allowedMediaTypes = allowedMediaTypes;
    }

    private boolean packContextWithCustomViolation(ConstraintValidatorContext context, String message) {
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(message)
                .addConstraintViolation();
        return false;
    }

    @Override
    public boolean isValid(MultipartFile value, ConstraintValidatorContext context) {
        // check size!

        if (!allowedMediaTypes.contains(value.getContentType())) {
            return packContextWithCustomViolation(
                    context,
                    "Invalid media type (" + value.getContentType() + "): only " + String.join("; ", allowedMediaTypes) + " are allowed"
            );
        }

        if(value.getSize() > maxSizeMB * 1024 * 1024) {
            return packContextWithCustomViolation(
                    context,
                    "File is too heavy: max size is " + maxSizeMB + " MB"
            );
        }

        try (InputStream input = value.getInputStream();
             ImageInputStream image = ImageIO.createImageInputStream(input)) {
            if (image == null) return false;
            var readers = ImageIO.getImageReaders(image);
            if (!readers.hasNext()) return false;
            var reader = readers.next();
            try {
                String format = reader.getFormatName();
                if (!format.equalsIgnoreCase("png") && !format.equalsIgnoreCase("jpeg")) return false;
                reader.setInput(image, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width != height) {
                    return packContextWithCustomViolation(context, "Image must have 1:1 aspect ratio");
                }
                if (height < minSide || height > maxSide) {
                    return packContextWithCustomViolation(
                            context, "Image side must be between " + minSide + "px and " + maxSide + "px");
                }
            } finally {
                reader.dispose();
            }
        } catch(IOException e) {
            return false;
        }

        return true;
    }
}
