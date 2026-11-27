
package com.utilitymeter;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class DigitTrainer {

    private static final String DATASET_ROOT = "dataset/digit_crops";
    private static final String MODEL_PATH = "models/meter-digit-model.txt";

    private static final double DATASET_FRACTION = 0.25;
    private static final double TEST_FRACTION = 0.20;
    private static final double LEARNING_RATE = 0.01;
    private static final int EPOCHS = 30;
    private static final long SEED = 42;

    public static void main(String[] args) throws Exception {

        File root = new File(DATASET_ROOT);

        if (!root.isDirectory()) {
            System.err.println("Dataset folder not found: "
                    + root.getAbsolutePath());
            return;
        }

        List<DigitSample> allSamples = new ArrayList<>();

        // Load the digit crops from folders 0 through 9.
        for (int digit = 0; digit <= 9; digit++) {
            File folder = new File(root, String.valueOf(digit));

            if (!folder.isDirectory()) {
                System.out.println("Missing digit folder: " + digit);
                continue;
            }

            File[] files = folder.listFiles();

            if (files == null) {
                continue;
            }

            for (File file : files) {
                if (!file.isFile()
                        || !file.getName().toLowerCase()
                        .endsWith(".png")) {
                    continue;
                }

                BufferedImage image = ImageIO.read(file);

                if (image == null
                        || image.getWidth() != 28
                        || image.getHeight() != 28) {
                    System.out.println(
                            "Skipping invalid image: " + file.getName());
                    continue;
                }

                double[] pixels = convertToPixels(image);
                allSamples.add(new DigitSample(pixels, digit));
            }
        }

        if (allSamples.size() < 2) {
            System.err.println("Not enough valid digit crops.");
            return;
        }

        System.out.println("Total valid crops: " + allSamples.size());

        // Use only 25% of all valid crops.
        Collections.shuffle(allSamples, new Random(SEED));

        int subsetSize = Math.max(2, (int) Math.round(
                allSamples.size() * DATASET_FRACTION));
        subsetSize = Math.min(subsetSize, allSamples.size());

        List<DigitSample> subset = new ArrayList<>(
                allSamples.subList(0, subsetSize));

        // Reserve 20% of the selected subset for testing.
        Collections.shuffle(subset, new Random(SEED + 1));

        int testSize = Math.max(1, (int) Math.round(
                subset.size() * TEST_FRACTION));
        testSize = Math.min(testSize, subset.size() - 1);

        List<DigitSample> testing = new ArrayList<>(
                subset.subList(0, testSize));

        List<DigitSample> training = new ArrayList<>(
                subset.subList(testSize, subset.size()));

        System.out.println("\n===== METER DIGIT TRAINING =====");
        System.out.println("Selected subset: " + subset.size());
        System.out.println("Training samples: " + training.size());
        System.out.println("Testing samples: " + testing.size());

        // Create a fresh network for meter-digit training.
        DigitNeuralNetwork model = new DigitNeuralNetwork();

        for (int epoch = 1; epoch <= EPOCHS; epoch++) {

            Collections.shuffle(training, new Random(SEED + epoch));

            double totalLoss = 0.0;

            for (DigitSample sample : training) {
                double[] probabilities = model.softmax(
                        model.predictScores(sample.pixels));

                totalLoss += model.crossEntropyLoss(
                        probabilities, sample.label);

                model.trainOne(
                        sample.pixels,
                        sample.label,
                        LEARNING_RATE);
            }

            double averageLoss = totalLoss / training.size();

            System.out.printf(
                    "Epoch %02d/%02d - Training loss: %.4f%n",
                    epoch, EPOCHS, averageLoss);
        }

        // Evaluate on samples not used for training.
        int correct = 0;

        for (DigitSample sample : testing) {
            int prediction = model.predict(sample.pixels);

            if (prediction == sample.label) {
                correct++;
            }
        }

        double accuracy = 100.0 * correct / testing.size();

        System.out.println("\n===== TEST RESULTS =====");
        System.out.println("Correct predictions: "
                + correct + "/" + testing.size());
        System.out.printf("Test accuracy: %.2f%%%n", accuracy);

        // Save separately; do not overwrite the original model.
        File modelFile = new File(MODEL_PATH);
        File parent = modelFile.getParentFile();

        if (parent != null && !parent.exists()
                && !parent.mkdirs()) {
            throw new IllegalStateException(
                    "Could not create model folder: "
                            + parent.getAbsolutePath());
        }

        model.saveModel(modelFile.getPath());

        System.out.println("Meter model saved to: "
                + modelFile.getAbsolutePath());
        System.out.println("Training complete.");
        System.out.println(
                "Note: this is an initial small-subset experiment.");
    }

    private static double[] convertToPixels(BufferedImage image) {

        double[] pixels = new double[28 * 28];
        int index = 0;

        for (int y = 0; y < 28; y++) {
            for (int x = 0; x < 28; x++) {

                int gray = image.getRGB(x, y) & 0xFF;

                // Normalize grayscale pixel brightness to 0 through 1.
                pixels[index++] = gray / 255.0;
            }
        }

        return pixels;
    }

    private static class DigitSample {
        final double[] pixels;
        final int label;

        DigitSample(double[] pixels, int label) {
            this.pixels = pixels;
            this.label = label;
        }
    }
}
