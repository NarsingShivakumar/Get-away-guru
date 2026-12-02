package com.TravelWebsite.GetAwayGuru.service;

import com.TravelWebsite.GetAwayGuru.model.HolidayPackage;
import com.TravelWebsite.GetAwayGuru.model.SeedImport;
import com.TravelWebsite.GetAwayGuru.model.SeedImage;
import com.TravelWebsite.GetAwayGuru.model.User;
import com.TravelWebsite.GetAwayGuru.repository.HolidayPackageRepository;
import com.TravelWebsite.GetAwayGuru.repository.SeedImportRepository;
import com.TravelWebsite.GetAwayGuru.repository.SeedImageRepository;
import com.TravelWebsite.GetAwayGuru.repository.UserRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;

@Component
public class Bootstrap implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(Bootstrap.class);
    private static final String IMPORT_ID = "legacy-catalog-original-paths-v2";
    private static final String ROOT = "images/Get Away Guru/";
    private static final int MAX_IMAGE_BYTES = 5 * 1024 * 1024;

    private final UserRepository users;
    private final HolidayPackageRepository packages;
    private final SeedImportRepository imports;
    private final SeedImageRepository images;
    private final PasswordEncoder encoder;
    private final ObjectMapper mapper;

    @Value("${app.admin.username}") private String admin;
    @Value("${app.admin.password}") private String password;
    @Value("${app.admin.email}") private String email;
    @Value("${app.seed.enabled}") private boolean seed;

    public Bootstrap(UserRepository users, HolidayPackageRepository packages,
                     SeedImportRepository imports, SeedImageRepository images, PasswordEncoder encoder,
                     ObjectMapper mapper) {
        this.users = users;
        this.packages = packages;
        this.imports = imports;
        this.images = images;
        this.encoder = encoder;
        this.mapper = mapper;
    }

    public record Seed(String key, String name, String description, String location,
                       HolidayPackage.Category category, HolidayPackage.Region region,
                       BigDecimal price, String image) {}

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void run(ApplicationArguments args) throws IOException {
        createAdmin();
        if (!seed || imports.existsById(IMPORT_ID)) return;

        var manifest = new ClassPathResource("seed/packages.json");
        if (!manifest.exists()) {
            throw new IllegalStateException("Missing seed/packages.json; generate the manifest first or set SEED_ENABLED=false");
        }
        List<Seed> data;
        try (var input = manifest.getInputStream()) {
            data = mapper.readValue(input, new TypeReference<List<Seed>>() {});
        }
        if (data == null || data.isEmpty()) throw new IllegalStateException("Empty seed manifest");
        Map<String, SeedImage> inventory = importImages();
        Set<String> seen = new HashSet<>();
        int inserted = 0, repaired = 0, unchanged = 0;
        for (Seed row : data) {
            validate(row, seen);
            SeedImage source = inventory.get(row.image());
            if (source == null) throw new IOException("Image not listed in inventory: " + row.image());
            byte[] bytes = source.imageData;
            String mime = source.contentType;

            var existing = packages.findBySeedKey(row.key());
            if (existing.isPresent()) {
                HolidayPackage p = existing.get();
                if (p.photo == null || p.photo.length == 0) {
                    attachImage(p, row.image(), bytes, mime);
                    packages.save(p);
                    repaired++;
                } else {
                    // Preserve administrator-uploaded images and edited package fields.
                    if (p.seedImagePath == null && Arrays.equals(p.photo, bytes)) {
                        p.seedImagePath = row.image();
                        packages.save(p);
                    }
                    unchanged++;
                }
                continue;
            }
            HolidayPackage p = new HolidayPackage();
            p.seedKey = row.key();
            p.name = row.name();
            p.description = row.description();
            p.location = row.location();
            p.category = row.category();
            p.region = row.region();
            p.price = row.price();
            attachImage(p, row.image(), bytes, mime);
            packages.save(p);
            inserted++;
        }
        packages.flush();
        imports.saveAndFlush(new SeedImport(IMPORT_ID));
        log.info("Catalog seed: {} source images, {} inserted, {} images repaired, {} existing packages retained", inventory.size(), inserted, repaired, unchanged);
    }

    private Map<String, SeedImage> importImages() throws IOException {
        var manifest = new ClassPathResource("seed/image-inventory.json");
        List<String> paths;
        try (var input = manifest.getInputStream()) {
            paths = mapper.readValue(input, new TypeReference<List<String>>() {});
        }
        if (paths == null || paths.isEmpty()) throw new IOException("Empty image inventory");
        Map<String, SeedImage> result = new HashMap<>();
        for (String path : paths) {
            byte[] bytes = readImage(path);
            String mime = PackageService.imageType(bytes);
            if (mime == null) throw new IOException("Unsupported image: " + path);
            var image = new SeedImage(path, mime, bytes);
            if (result.putIfAbsent(path, image) != null) throw new IOException("Duplicate image inventory path: " + path);
            images.save(image);
        }
        images.flush();
        return result;
    }

    private void createAdmin() {
        String name = AuthService.normalize(admin);
        if (!users.existsByUsername(name)) {
            if (password.length() < 12) throw new IllegalStateException("Set ADMIN_PASSWORD to at least 12 characters");
            AuthService.validatePassword(password);
            users.save(new User(name, encoder.encode(password), email, null, User.Role.ADMIN));
        }
    }

    private static void validate(Seed s, Set<String> seen) {
        if (s == null || s.key() == null || !s.key().matches("[a-f0-9]{64}") || !seen.add(s.key()) ||
                s.name() == null || s.name().isBlank() || s.description() == null ||
                s.location() == null || s.location().isBlank() || s.category() == null || s.region() == null ||
                s.price() == null || s.price().signum() <= 0) {
            throw new IllegalStateException("Invalid or duplicate seed record: " + s);
        }
    }

    private static byte[] readImage(String path) throws IOException {
        if (path == null || !path.startsWith(ROOT) || path.contains("\\") ||
                Arrays.stream(path.split("/")).anyMatch(x -> x.equals("..") || x.equals("."))) {
            throw new IOException("Invalid image path: " + path);
        }
        var resource = new ClassPathResource("seed/" + path);
        try (var input = resource.getInputStream()) {
            byte[] bytes = input.readNBytes(MAX_IMAGE_BYTES + 1);
            if (bytes.length == 0 || bytes.length > MAX_IMAGE_BYTES) {
                throw new IOException("Invalid image size: " + path);
            }
            return bytes;
        }
    }

    private static void attachImage(HolidayPackage p, String path, byte[] bytes, String mime) {
        p.photo = bytes;
        p.imageContentType = mime;
        p.seedImagePath = path;
    }
}
