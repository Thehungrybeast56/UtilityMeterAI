
package com.utilitymeter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;

public class MeterReadingPrototype {

    private static final String MODEL_PATH =
            "models/meter-digit-model.txt";

    private static final String IMAGE_ROOT =
            "dataset/image";

    private static final String ANNOTATION_PATH =
            "dataset/annonations/"
            + "export-coco-2019-06-11T14_40_00.348423.json";

    public static void main(String[] args) throws Exception {

        File modelFile = new File(MODEL_PATH);
        File annotationFile = new File(ANNOTATION_PATH);
        File imageRoot = new File(IMAGE_ROOT);

        if (!modelFile.isFile()) {
            System.err.println(
                    "Model not found: " + modelFile.getAbsolutePath());
            return;
        }

        if (!annotationFile.isFile()) {
            System.err.println(
                    "Annotation file not found: "
                            + annotationFile.getAbsolutePath());
            return;
        }

        if (!imageRoot.isDirectory()) {
            System.err.println(
                    "Image folder not found: "
                            + imageRoot.getAbsolutePath());
            return;
        }

        // Load the saved model. No training takes place here.
        DigitNeuralNetwork model = new DigitNeuralNetwork();
        model.loadModel(MODEL_PATH);

        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(annotationFile);

        // Category ID -> category name, e.g. "Text 0".
        Map<Integer, String> categoryNames = new HashMap<>();

        for (JsonNode category : root.path("categories")) {
            categoryNames.put(
                    category.path("id").asInt(),
                    category.path("name").asText());
        }

        // COCO image IDs are strings in this dataset.
        Map<String, JsonNode> imageRecords = new LinkedHashMap<>();

        for (JsonNode image : root.path("images")) {
            String imageId = image.path("id").asText();
            imageRecords.put(imageId, image);
        }

        // Group annotations using the string image IDs.
        Map<String, List<JsonNode>> annotations = new HashMap<>();

        for (JsonNode annotation : root.path("annotations")) {
            String imageId = annotation.path("image_id").asText();

            annotations.computeIfAbsent(
                    imageId, key -> new ArrayList<>())
                    .add(annotation);
        }

        // Index local images by their trailing filename number.
        Map<String, File> localImages = new HashMap<>();
        collectImages(imageRoot, localImages);

        System.out.println(
                "===== FULL METER READING PROTOTYPE =====");
        System.out.println("Saved model loaded successfully.");
        System.out.println(
                "JSON image records: " + imageRecords.size());
        System.out.println(
                "JSON annotations: " + root.path("annotations").size());
        System.out.println(
                "Local images indexed: " + localImages.size());

        int processed = 0;
        int missingImages = 0;
        int failedImages = 0;

        for (Map.Entry<String, JsonNode> entry
                : imageRecords.entrySet()) {

            String imageId = entry.getKey();
            JsonNode record = entry.getValue();

            String originalName = new File(
                    record.path("file_name").asText()).getName();

            String imageKey = trailingNumber(originalName);
            File imageFile = imageKey == null
                    ? null : localImages.get(imageKey);

            if (imageFile == null) {
                System.out.println(
                        "Local image not found for: " + originalName);
                missingImages++;
                continue;
            }

            BufferedImage meterImage = ImageIO.read(imageFile);

            if (meterImage == null) {
                System.out.println(
                        "Could not read image: " + imageFile.getName());
                failedImages++;
                continue;
            }

            List<JsonNode> digitAnnotations = new ArrayList<>(
                    annotations.getOrDefault(
                            imageId, Collections.emptyList()));

            if (digitAnnotations.isEmpty()) {
                continue;
            }

            // Order the annotated regions from left to right.
            digitAnnotations.sort(
                    Comparator.comparingDouble(
                            a -> a.path("bbox").path(0).asDouble()));

            StringBuilder expectedReading = new StringBuilder();
            StringBuilder predictedReading = new StringBuilder();
            int validDigits = 0;

            for (JsonNode annotation : digitAnnotations) {

                JsonNode bbox = annotation.path("bbox");

                if (!bbox.isArray() || bbox.size() < 4) {
                    continue;
                }

                double bx = bbox.get(0).asDouble();
                double by = bbox.get(1).asDouble();
                double bw = bbox.get(2).asDouble();
                double bh = bbox.get(3).asDouble();

                // COCO boxes are [x, y, width, height].
                int x1 = Math.max(0, (int) Math.floor(bx));
                int y1 = Math.max(0, (int) Math.floor(by));
                int x2 = Math.min(
                        meterImage.getWidth(),
                        (int) Math.ceil(bx + bw));
                int y2 = Math.min(
                        meterImage.getHeight(),
                        (int) Math.ceil(by + bh));

                if (x2 <= x1 || y2 <= y1) {
                    continue;
                }

                BufferedImage crop = meterImage.getSubimage(
                        x1, y1, x2 - x1, y2 - y1);

                BufferedImage resized = resizeTo28x28(crop);

                double[] pixels = convertToPixels(resized);
                int prediction = model.predict(pixels);

                // Use the actual category name, not the category ID.
                int categoryId =
                        annotation.path("category_id").asInt();

                String categoryName = categoryNames.get(categoryId);

                if (categoryName != null
                        && categoryName.matches("Text [0-9]")) {
                    expectedReading.append(
                            categoryName.substring("Text ".length()));
                } else {
                    expectedReading.append("?");
                }

                predictedReading.append(prediction);
                validDigits++;
            }

            if (validDigits == 0) {
                continue;
            }

            processed++;

            System.out.println("\nMeter image: " + imageFile.getName());
            System.out.println(
                    "Expected digits:  " + expectedReading);
            System.out.println(
                    "Predicted digits: " + predictedReading);
            System.out.println(
                    "Digits processed: " + validDigits);
        }

        System.out.println("\n===== SUMMARY =====");
        System.out.println("Meter images processed: " + processed);
        System.out.println("Images not found: " + missingImages);
        System.out.println("Images unreadable: " + failedImages);
        System.out.println(
                "Note: annotations provide the digit locations.");
        System.out.println(
                "This prototype does not yet locate digits "
                        + "automatically in unannotated photographs.");
    }

    private static BufferedImage resizeTo28x28(
            BufferedImage source) {

        BufferedImage resized = new BufferedImage(
                28, 28, BufferedImage.TYPE_INT_RGB);

        Graphics2D graphics = resized.createGraphics();

        graphics.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        graphics.drawImage(source, 0, 0, 28, 28, null);
        graphics.dispose();

        return resized;
    }

    private static double[] convertToPixels(BufferedImage image) {

        double[] pixels = new double[28 * 28];
        int index = 0;

        for (int y = 0; y < 28; y++) {
            for (int x = 0; x < 28; x++) {

                int rgb = image.getRGB(x, y);

                int red = (rgb >> 16) & 0xFF;
                int green = (rgb >> 8) & 0xFF;
                int blue = rgb & 0xFF;

                int gray = (red + green + blue) / 3;
                pixels[index++] = gray / 255.0;
            }
        }

        return pixels;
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
                continue;
            }

            String name = file.getName().toLowerCase();

            if (!(name.endsWith(".jpg")
                    || name.endsWith(".jpeg")
                    || name.endsWith(".png"))) {
                continue;
            }

            String key = trailingNumber(file.getName());

            if (key != null) {
                images.putIfAbsent(key, file);
            }
        }
    }

    private static String trailingNumber(String filename) {

        java.util.regex.Matcher matcher =
                java.util.regex.Pattern
                        .compile("(\\d+)(?=\\.[^.]+$)")
                        .matcher(filename);

        if (matcher.find()) {
            return matcher.group(1);
        }

        return null;
    }
}
