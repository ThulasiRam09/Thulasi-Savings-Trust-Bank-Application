package com.bank.service;

import com.bank.exception.ResourceNotFoundException;
import com.bank.model.CustomerIdentity;
import com.bank.model.CustomerProfilePhoto;
import com.bank.repository.CustomerIdentityRepository;
import com.bank.repository.CustomerProfilePhotoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;

@Service
public class CustomerProfilePhotoService {

    private static final long MAX_IMAGE_BYTES = 2 * 1024 * 1024;
    private static final int MAX_IMAGE_DIMENSION = 2048;

    private final CustomerIdentityRepository customerRepository;
    private final CustomerProfilePhotoRepository photoRepository;

    public CustomerProfilePhotoService(CustomerIdentityRepository customerRepository,
                                       CustomerProfilePhotoRepository photoRepository) {
        this.customerRepository = customerRepository;
        this.photoRepository = photoRepository;
    }

    @Transactional
    public void save(Long customerId, MultipartFile upload) {
        if (upload == null || upload.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose an image to upload");
        }
        if (upload.getSize() > MAX_IMAGE_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Image must be 2 MB or smaller");
        }

        EncodedImage image = validateAndNormalize(upload);
        CustomerIdentity customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile was not found"));
        CustomerProfilePhoto photo = photoRepository.findByCustomer_Id(customerId)
                .orElseGet(() -> new CustomerProfilePhoto(customer, image.contentType(), image.bytes()));
        photo.replace(image.contentType(), image.bytes());
        photoRepository.save(photo);
    }

    @Transactional(readOnly = true)
    public CustomerProfilePhoto get(Long customerId) {
        return photoRepository.findByCustomer_Id(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Profile photo was not found"));
    }

    @Transactional(readOnly = true)
    public boolean exists(Long customerId) {
        return photoRepository.existsByCustomer_Id(customerId);
    }

    @Transactional
    public void delete(Long customerId) {
        photoRepository.deleteByCustomer_Id(customerId);
    }

    private EncodedImage validateAndNormalize(MultipartFile upload) {
        try {
            byte[] uploadedBytes = upload.getBytes();
            try (ImageInputStream input = ImageIO.createImageInputStream(
                    new ByteArrayInputStream(uploadedBytes))) {
                if (input == null) {
                    throw invalidImage();
                }
                Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
                if (!readers.hasNext()) {
                    throw invalidImage();
                }
                ImageReader reader = readers.next();
                try {
                    reader.setInput(input, true, true);
                    String format = reader.getFormatName().toLowerCase();
                    if (!format.equals("jpeg") && !format.equals("jpg") && !format.equals("png")) {
                        throw invalidImage();
                    }
                    int width = reader.getWidth(0);
                    int height = reader.getHeight(0);
                    if (width < 1 || height < 1
                            || width > MAX_IMAGE_DIMENSION || height > MAX_IMAGE_DIMENSION) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                                "Image dimensions must be 2048 by 2048 pixels or smaller");
                    }
                    BufferedImage decoded = reader.read(0);
                    String normalizedFormat = format.equals("png") ? "png" : "jpg";
                    ByteArrayOutputStream output = new ByteArrayOutputStream();
                    if (!ImageIO.write(decoded, normalizedFormat, output)) {
                        throw invalidImage();
                    }
                    byte[] normalizedBytes = output.toByteArray();
                    if (normalizedBytes.length > MAX_IMAGE_BYTES) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                                "Image must be 2 MB or smaller");
                    }
                    return new EncodedImage(
                            normalizedFormat.equals("png") ? "image/png" : "image/jpeg",
                            normalizedBytes);
                } finally {
                    reader.dispose();
                }
            }
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The selected file is not a valid image", exception);
        }
    }

    private ResponseStatusException invalidImage() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Choose a valid JPEG or PNG image");
    }

    private record EncodedImage(String contentType, byte[] bytes) {
    }
}
