
package com.utilitymeter;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Loads and validates the Kaggle Digit Recognizer dataset.
 * Reads data/train.csv relative to the Maven project root.
 */
public class DigitDatasetLoader {

    /**
     * Represents one digit image, its label, and normalized pixel values.
     */
    public static class DigitSample {
        private final int label;
        private final double[] pixels;

        public DigitSample(int label, double[] pixels) {
            this.label = label;
            this.pixels = pixels;
        }

        public int label() {
            return label;
        }

        public double[] pixels() {
            return pixels;
        }
    }

    /**
     * Loads and validates the CSV dataset.
     *
     * Expected format:
     * label,pixel0,pixel1,...,pixel783
     *
     * Each image contains 784 pixel values.
     */
    public static List<DigitSample> loadDataset(String filePath)
            throws IOException {

        Path path = Paths.get(filePath);
        List<DigitSample> samples = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(path)) {

            String headerLine = reader.readLine();

            if (headerLine == null) {
                throw new IllegalArgumentException(
                        "The CSV file is empty.");
            }

            String[] headerCols = headerLine.split(",", -1);

            if (headerCols.length != 785
                    || !headerCols[0].trim()
                            .equalsIgnoreCase("label")) {
                throw new IllegalArgumentException(
                        "Invalid CSV header. Expected 785 columns "
                        + "starting with 'label', found "
                        + headerCols.length + " columns.");
            }

            String line;
            int rowNumber = 1;

            while ((line = reader.readLine()) != null) {
                rowNumber++;

                if (line.trim().isEmpty()) {
                    continue;
                }

                String[] cols = line.split(",", -1);

                if (cols.length != 785) {
                    throw new IllegalArgumentException(
                            "Invalid row length at line "
                            + rowNumber + ". Expected 785 columns, found "
                            + cols.length + " columns.");
                }

                int label;

                try {
                    label = Integer.parseInt(cols[0].trim());
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(
                            "Invalid label at line " + rowNumber
                            + ": '" + cols[0] + "'");
                }

                if (label < 0 || label > 9) {
                    throw new IllegalArgumentException(
                            "Invalid label at line " + rowNumber
                            + ": " + label + ". Must be between 0 and 9.");
                }

                double[] pixels = new double[784];

                for (int i = 0; i < 784; i++) {
                    double pixelVal;

                    try {
                        pixelVal = Double.parseDouble(
                                cols[i + 1].trim());
                    } catch (NumberFormatException e) {
                        throw new IllegalArgumentException(
                                "Invalid pixel at line " + rowNumber
                                + ", pixel index " + i + ": '"
                                + cols[i + 1] + "'");
                    }

                    if (!Double.isFinite(pixelVal)
                            || pixelVal < 0.0
                            || pixelVal > 255.0) {
                        throw new IllegalArgumentException(
                                "Invalid pixel value at line "
                                + rowNumber + ", pixel index " + i
                                + ": " + pixelVal
                                + ". Must be between 0 and 255.");
                    }

                    // Normalize pixel values from 0-255 to 0-1.
                    pixels[i] = pixelVal / 255.0;
                }

                samples.add(new DigitSample(label, pixels));
            }
        }

        return samples;
    }

    public static void main(String[] args) {
        String csvPath = "utilitymeter-ai/data/train.csv";

        System.out.println(
                "Attempting to load dataset from: " + csvPath);

        try {
            long startTime = System.currentTimeMillis();

            List<DigitSample> dataset = loadDataset(csvPath);

            long endTime = System.currentTimeMillis();

            System.out.println(
                    "Dataset loaded successfully in "
                    + (endTime - startTime) + " ms.");

            System.out.println(
                    "Number of rows loaded: " + dataset.size());

            if (!dataset.isEmpty()) {
                DigitSample firstExample = dataset.get(0);

                System.out.println(
                        "Number of pixels per image: "
                        + firstExample.pixels().length);

                System.out.println(
                        "Label of the first example: "
                        + firstExample.label());

                System.out.print(
                        "First 10 normalized pixel values: [");

                for (int i = 0;
                        i < Math.min(10, firstExample.pixels().length);
                        i++) {

                    System.out.printf(
                            "%.4f%s",
                            firstExample.pixels()[i],
                            i == Math.min(10,
                                    firstExample.pixels().length) - 1
                                    ? "" : ", ");
                }

                System.out.println("]");
            } else {
                System.out.println(
                        "Warning: Dataset contains no data rows.");
            }

        } catch (Exception e) {
            System.err.println(
                    "Dataset loading failed: " + e.getMessage());
        }
    }
}
