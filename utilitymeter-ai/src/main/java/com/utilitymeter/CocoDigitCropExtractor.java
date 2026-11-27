
package com.utilitymeter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class CocoDigitCropExtractor {

    private static final String JSON_PATH =
            "dataset/annonations/export-coco-2019-06-11T14_40_00.348423.json";

    private static final String IMAGE_ROOT = "dataset/image";
    private static final String OUTPUT_ROOT = "dataset/digit_crops";
    private static final int CROP_SIZE = 28;

    public static void main(String[] args) throws Exception {

        File jsonFile = new File(JSON_PATH);
        File imageRoot = new File(IMAGE_ROOT);

        if (!jsonFile.isFile()) {
            System.err.println("JSON file not found: "
                    + jsonFile.getAbsolutePath());
            return;
        }

        if (!imageRoot.isDirectory()) {
            System.err.println("Image folder not found: "
                    + imageRoot.getAbsolutePath());
            return;
        }

        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(jsonFile);

        JsonNode images = root.path("images");
        JsonNode annotations = root.path("annotations");
        JsonNode categories = root.path("categories");

        if (!images.isArray() || !annotations.isArray()
                || !categories.isArray()) {
            System.err.println("Invalid COCO JSON structure.");
            return;
        }

        Map<String, File> localImages = new HashMap<>();
        Map<String, String> categoryLabels = new HashMap<>();

        collectImages(imageRoot, localImages);

        System.out.println("Local images indexed: "
                + localImages.size());

        if (localImages.isEmpty()) {
            System.err.println("No JPG or JPEG images found.");
            return;
        }

        // Convert category IDs to digit labels.
        for (JsonNode category : categories) {
            String id = category.path("id").asText();
            String name = category.path("name").asText();

            if (name.matches("Text [0-9]")) {
                categoryLabels.put(id, name.substring(5));
            }
        }

        // Match each COCO image record to a local image.
        Map<String, File> imageFilesById = new HashMap<>();

        for (JsonNode image : images) {
            String imageId = image.path("id").asText();
            String fileName = image.path("file_name").asText();

            String basename;

            try {
                String decodedPath = URLDecoder.decode(
                        URI.create(fileName).getPath(),
                        StandardCharsets.UTF_8);
                basename = new File(decodedPath).getName();
            } catch (Exception e) {
                basename = new File(fileName).getName();
            }

            String number = extractTrailingNumber(basename);

            if (number != null) {
                File match = localImages.get(number);

                if (match != null) {
                    imageFilesById.put(imageId, match);
                }
            }
        }

        System.out.println("JSON images: " + images.size());
        System.out.println("Images matched: "
                + imageFilesById.size());

        int saved = 0;
        int skipped = 0;

        for (JsonNode annotation : annotations) {

            String imageId =
                    annotation.path("image_id").asText();
            String categoryId =
                    annotation.path("category_id").asText();

            File source = imageFilesById.get(imageId);
            String digit = categoryLabels.get(categoryId);
            JsonNode bbox = annotation.path("bbox");

            if (source == null || digit == null
                    || !bbox.isArray() || bbox.size() != 4) {
                skipped++;
                continue;
            }

            BufferedImage original = ImageIO.read(source);

            if (original == null) {
                skipped++;
                continue;
            }

            int x = (int) Math.floor(bbox.get(0).asDouble());
            int y = (int) Math.floor(bbox.get(1).asDouble());
            int width = (int) Math.ceil(bbox.get(2).asDouble());
            int height = (int) Math.ceil(bbox.get(3).asDouble());

            // Keep the bounding box inside the image.
            x = Math.max(0, x);
            y = Math.max(0, y);

            if (x >= original.getWidth()
                    || y >= original.getHeight()) {
                skipped++;
                continue;
            }

            width = Math.min(width, original.getWidth() - x);
            height = Math.min(height, original.getHeight() - y);

            if (width <= 0 || height <= 0) {
                skipped++;
                continue;
            }

            BufferedImage crop = original.getSubimage(
                    x, y, width, height);

            BufferedImage resized = new BufferedImage(
                    CROP_SIZE, CROP_SIZE,
                    BufferedImage.TYPE_BYTE_GRAY);

            Graphics2D graphics = resized.createGraphics();

            graphics.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            graphics.drawImage(
                    crop, 0, 0, CROP_SIZE, CROP_SIZE, null);

            graphics.dispose();

            File outputFolder = new File(
                    OUTPUT_ROOT + File.separator + digit);

            if (!outputFolder.exists()
                    && !outputFolder.mkdirs()) {
                skipped++;
                continue;
            }

            File output = new File(
                    outputFolder,
                    String.format(Locale.ROOT,
                            "crop_%04d.png", saved + 1));

            if (ImageIO.write(resized, "png", output)) {
                saved++;
            } else {
                skipped++;
            }
        }

        System.out.println("\n===== DIGIT CROP EXTRACTION =====");
        System.out.println("Annotations: " + annotations.size());
        System.out.println("Images matched: "
                + imageFilesById.size());
        System.out.println("Crops saved: " + saved);
        System.out.println("Annotations skipped: " + skipped);
        System.out.println("Output folder: "
                + new File(OUTPUT_ROOT).getAbsolutePath());
        System.out.println("Done.");
    }

    private static void collectImages(
            File folder, Map<String, File> images) {

        File[] files = folder.listFiles();

        if (files == null) {
            return;
        }

        for (File file : files) {

            if (file.isDirectory()) {
                collectImages(file, images);

            } else if (file.getName().matches(
                    "(?i).*\\.(jpg|jpeg)$")) {

                String number =
                        extractTrailingNumber(file.getName());

                if (number != null) {
                    // Keep the first occurrence of a number.
                    // Avoid silently replacing it with another file.
                    images.putIfAbsent(number, file);
                }
            }
        }
    }

    private static String extractTrailingNumber(String fileName) {

        java.util.regex.Matcher matcher =
                java.util.regex.Pattern.compile(
                        "(\\d+)(?=\\.[^.]+$)")
                        .matcher(fileName);

        if (matcher.find()) {
            return matcher.group(1);
        }

        return null;
    }
}

