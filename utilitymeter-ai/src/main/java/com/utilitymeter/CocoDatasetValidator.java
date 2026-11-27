
package com.utilitymeter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.awt.image.BufferedImage;
import java.io.File;
import java.net.URI;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;

public class CocoDatasetValidator {

    private static final String JSON_PATH =
            "dataset/annonations/export-coco-2019-06-11T14_40_00.348423.json";

    private static final String IMAGE_ROOT = "dataset/image";

    public static void main(String[] args) throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(new File(JSON_PATH));

        JsonNode images = root.path("images");
        JsonNode annotations = root.path("annotations");
        JsonNode categories = root.path("categories");

        Map<String, File> localImages = new HashMap<>();
        Map<Integer, String> categoryLabels = new HashMap<>();

        // Store image dimensions as strings, e.g. "2560x1440".
        Map<String, String> imageDimensions = new HashMap<>();

        File imageFolder = new File(IMAGE_ROOT);

        if (!imageFolder.isDirectory()) {
            System.err.println("Image folder not found: "
                    + imageFolder.getAbsolutePath());
            return;
        }

        collectImages(imageFolder, localImages);

        for (JsonNode category : categories) {
            categoryLabels.put(
                    category.path("id").asInt(),
                    category.path("name").asText()
            );
        }

        int matched = 0;
        int missing = 0;
        int unreadable = 0;
        int invalidBoxes = 0;

        Set<String> imagesWithAnnotations = new HashSet<>();

        for (JsonNode annotation : annotations) {
            imagesWithAnnotations.add(
                    annotation.path("image_id").asText()
            );
        }

        for (JsonNode image : images) {
            String imageId = image.path("id").asText();
            String url = image.path("file_name").asText();

            String filename = new File(
                    URI.create(url).getPath()
            ).getName();

            String number = filename.replaceFirst(
                    "(?i)^.*-(\\d+)\\.[^.]+$", "$1"
            );

            File localFile = localImages.get(
                    number.toLowerCase(Locale.ROOT)
            );

            if (localFile == null) {
                missing++;
                System.out.println("Missing image: " + filename);
                continue;
            }

            matched++;

            BufferedImage buffered = ImageIO.read(localFile);

            if (buffered == null) {
                unreadable++;
                System.out.println(
                        "Unreadable image: " + localFile.getPath()
                );
                continue;
            }

            imageDimensions.put(
                    imageId,
                    buffered.getWidth() + "x" + buffered.getHeight()
            );
        }

        for (JsonNode annotation : annotations) {
            String imageId = annotation.path("image_id").asText();
            int categoryId = annotation.path("category_id").asInt();
            JsonNode bbox = annotation.path("bbox");

            if (!categoryLabels.containsKey(categoryId)) {
                invalidBoxes++;
                System.out.println(
                        "Unknown category ID: " + categoryId
                );
                continue;
            }

            if (bbox.size() != 4
                    || !imageDimensions.containsKey(imageId)) {
                invalidBoxes++;
                continue;
            }

            String dimensionText = imageDimensions.get(imageId);
            String[] dimensions = dimensionText.split("x");

            double width = Double.parseDouble(dimensions[0]);
            double height = Double.parseDouble(dimensions[1]);

            double x = bbox.get(0).asDouble();
            double y = bbox.get(1).asDouble();
            double boxWidth = bbox.get(2).asDouble();
            double boxHeight = bbox.get(3).asDouble();

            if (x < 0 || y < 0
                    || boxWidth <= 0 || boxHeight <= 0
                    || x + boxWidth > width + 1
                    || y + boxHeight > height + 1) {
                invalidBoxes++;
            }
        }

        System.out.println("\n===== DATASET VALIDATION =====");
        System.out.println("JSON images: " + images.size());
        System.out.println("Local images: " + localImages.size());
        System.out.println("Matched images: " + matched);
        System.out.println("Missing images: " + missing);
        System.out.println("Unreadable images: " + unreadable);
        System.out.println("Annotations: " + annotations.size());
        System.out.println("Categories: " + categories.size());
        System.out.println("Images with annotations: "
                + imagesWithAnnotations.size());
        System.out.println("Invalid boxes/category IDs: "
                + invalidBoxes);

        System.out.println("\nDigit classes:");
        for (Map.Entry<Integer, String> entry
                : categoryLabels.entrySet()) {
            System.out.println(
                    entry.getKey() + " = " + entry.getValue()
            );
        }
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

                String base = file.getName().replaceFirst(
                        "(?i)\\.[^.]+$", ""
                );

                images.put(
                        base.toLowerCase(Locale.ROOT), file
                );
            }
        }
    }
}

