
package com.utilitymeter;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class MeterDigitTrainer {

    private static final String DATASET_ROOT = "dataset/digit_crops";
    private static final String MODEL_PATH = "models/meter-digit-model.txt";

    // Dataset split
    private static final double TRAIN_FRACTION = 0.70;
    private static final double VALIDATION_FRACTION = 0.15;
    private static final double TEST_FRACTION = 0.15;

    // Training configuration
    private static final double LEARNING_RATE = 0.01;
    private static final int EPOCHS = 200;
    private static final long SEED = 42;

    public static void main(String[] args) throws Exception {

        File root = new File(DATASET_ROOT);

        if (!root.isDirectory()) {
            System.err.println("Dataset folder not found: "
                    + root.getAbsolutePath());
            return;
        }

        List<DigitSample> allSamples = new ArrayList<>();

        int[] classCounts = new int[10];

        // =========================================
        // 1. LOAD DATASET
        // =========================================

        for (int digit = 0; digit <= 9; digit++) {

            File folder = new File(root, String.valueOf(digit));
            File[] files = folder.listFiles();

            if (files == null) {
                System.out.println(
                        "Missing or empty digit folder: " + digit);
                continue;
            }

            for (File file : files) {

                if (!file.isFile()
                        || !file.getName().toLowerCase().endsWith(".png")) {
                    continue;
                }

                BufferedImage image = ImageIO.read(file);

                if (image == null
                        || image.getWidth() != 28
                        || image.getHeight() != 28) {
                    continue;
                }

                double[] pixels = convertToPixels(image);

                allSamples.add(new DigitSample(pixels, digit));

                classCounts[digit]++;
            }
        }

        if (allSamples.size() < 10) {
            System.err.println("Not enough valid digit crops.");
            return;
        }

        // =========================================
        // 2. DATASET INFORMATION
        // =========================================

        System.out.println("\n===== DATASET INFORMATION =====");

        System.out.println("Total valid meter digit images: "
                + allSamples.size());

        for (int digit = 0; digit < 10; digit++) {

            System.out.println(
                    "Digit " + digit + ": "
                            + classCounts[digit] + " images");
        }

        // =========================================
        // 3. SPLIT DATASET
        // =========================================

        Collections.shuffle(allSamples, new Random(SEED));

        int total = allSamples.size();

        int trainSize = (int) (total * TRAIN_FRACTION);

        int validationSize =
                (int) (total * VALIDATION_FRACTION);

        int testSize = total - trainSize - validationSize;

        List<DigitSample> training = new ArrayList<>(
                allSamples.subList(0, trainSize));

        List<DigitSample> validation = new ArrayList<>(
                allSamples.subList(
                        trainSize,
                        trainSize + validationSize));

        List<DigitSample> testing = new ArrayList<>(
                allSamples.subList(
                        trainSize + validationSize,
                        total));

        if (training.isEmpty()
                || validation.isEmpty()
                || testing.isEmpty()) {

            System.err.println(
                    "Dataset is too small for the selected split.");

            return;
        }

        System.out.println("\n===== DATASET SPLIT =====");

        System.out.println("Training samples: " + training.size());
        System.out.println("Validation samples: " + validation.size());
        System.out.println("Testing samples: " + testing.size());

        // =========================================
        // 4. INITIALIZE MODEL
        // =========================================

        DigitNeuralNetwork model = new DigitNeuralNetwork();

        double bestValidationLoss = Double.MAX_VALUE;

        File modelFile = new File(MODEL_PATH);

        File parent = modelFile.getParentFile();

        if (parent != null
                && !parent.exists()
                && !parent.mkdirs()) {

            throw new IllegalStateException(
                    "Could not create model folder: "
                            + parent.getAbsolutePath());
        }

        // =========================================
        // 5. TRAINING
        // =========================================

        System.out.println("\n===== STARTING TRAINING =====");

        for (int epoch = 1; epoch <= EPOCHS; epoch++) {

            Collections.shuffle(
                    training,
                    new Random(SEED + epoch));

            double totalTrainingLoss = 0.0;

            // Training phase
            for (DigitSample sample : training) {

                double[] probabilities = model.softmax(
                        model.predictScores(sample.pixels));

                totalTrainingLoss += model.crossEntropyLoss(
                        probabilities,
                        sample.label);

                model.trainOne(
                        sample.pixels,
                        sample.label,
                        LEARNING_RATE);
            }

            double averageTrainingLoss =
                    totalTrainingLoss / training.size();

            // =====================================
            // 6. VALIDATION
            // =====================================

            double validationLoss = 0.0;

            int validationCorrect = 0;

            for (DigitSample sample : validation) {

                double[] probabilities = model.softmax(
                        model.predictScores(sample.pixels));

                validationLoss += model.crossEntropyLoss(
                        probabilities,
                        sample.label);

                if (model.predict(sample.pixels)
                        == sample.label) {

                    validationCorrect++;
                }
            }

            validationLoss /= validation.size();

            double validationAccuracy =
                    100.0 * validationCorrect / validation.size();

            System.out.printf(
                    "Epoch %03d/%03d | Training Loss: %.4f "
                            + "| Validation Loss: %.4f "
                            + "| Validation Accuracy: %.2f%%%n",
                    epoch,
                    EPOCHS,
                    averageTrainingLoss,
                    validationLoss,
                    validationAccuracy);

            // Save model with the lowest validation loss
            if (validationLoss < bestValidationLoss) {

                bestValidationLoss = validationLoss;

                model.saveModel(modelFile.getPath());

                System.out.println("  Best model saved.");
            }
        }

        // =========================================
        // 7. LOAD BEST MODEL
        // =========================================

        System.out.println("\n===== LOADING BEST MODEL =====");

        model.loadModel(modelFile.getPath());

        // =========================================
        // 8. FINAL TEST EVALUATION
        // =========================================

        int[][] confusionMatrix = new int[10][10];

        int correct = 0;

        for (DigitSample sample : testing) {

            int actual = sample.label;

            int predicted = model.predict(sample.pixels);

            confusionMatrix[actual][predicted]++;

            if (actual == predicted) {
                correct++;
            }
        }

        // =========================================
        // 9. CALCULATE ACCURACY
        // =========================================

        double testAccuracy =
                100.0 * correct / testing.size();

        System.out.println("\n===== FINAL TEST RESULTS =====");

        System.out.println("Test samples: " + testing.size());

        System.out.println(
                "Correct predictions: "
                        + correct + "/" + testing.size());

        System.out.printf(
                "Test Accuracy: %.2f%%%n",
                testAccuracy);

        // =========================================
        // 10. PRECISION, RECALL AND F1-SCORE
        // =========================================

        double totalPrecision = 0.0;

        double totalRecall = 0.0;

        double totalF1 = 0.0;

        System.out.println("\n===== CLASSIFICATION REPORT =====");

        System.out.printf(
                "%-10s %-12s %-12s %-12s %-10s%n",
                "Digit",
                "Precision",
                "Recall",
                "F1-Score",
                "Support");

        for (int digit = 0; digit < 10; digit++) {

            int truePositive =
                    confusionMatrix[digit][digit];

            int falsePositive = 0;

            int falseNegative = 0;

            int support = 0;

            for (int i = 0; i < 10; i++) {

                support += confusionMatrix[digit][i];

                if (i != digit) {

                    falsePositive += confusionMatrix[i][digit];

                    falseNegative += confusionMatrix[digit][i];
                }
            }

            double precision =
                    (truePositive + falsePositive == 0)
                            ? 0.0
                            : (double) truePositive
                            / (truePositive + falsePositive);

            double recall =
                    (truePositive + falseNegative == 0)
                            ? 0.0
                            : (double) truePositive
                            / (truePositive + falseNegative);

            double f1 =
                    (precision + recall == 0)
                            ? 0.0
                            : 2.0 * precision * recall
                            / (precision + recall);

            totalPrecision += precision;

            totalRecall += recall;

            totalF1 += f1;

            System.out.printf(
                    "%-10d %-12.4f %-12.4f %-12.4f %-10d%n",
                    digit,
                    precision,
                    recall,
                    f1,
                    support);
        }

        // =========================================
        // 11. MACRO AVERAGES
        // =========================================

        System.out.println("\n===== MACRO AVERAGES =====");

        System.out.printf(
                "Macro Precision: %.4f%n",
                totalPrecision / 10.0);

        System.out.printf(
                "Macro Recall: %.4f%n",
                totalRecall / 10.0);

        System.out.printf(
                "Macro F1-Score: %.4f%n",
                totalF1 / 10.0);

        // =========================================
        // 12. CONFUSION MATRIX
        // =========================================

        System.out.println("\n===== CONFUSION MATRIX =====");

        System.out.print("Actual\\Pred ");

        for (int i = 0; i < 10; i++) {
            System.out.printf("%5d", i);
        }

        System.out.println();

        for (int i = 0; i < 10; i++) {

            System.out.printf("%-12d", i);

            for (int j = 0; j < 10; j++) {

                System.out.printf(
                        "%5d",
                        confusionMatrix[i][j]);
            }

            System.out.println();
        }

        // =========================================
        // 13. TRAINING SUMMARY
        // =========================================

        System.out.println("\n===== TRAINING SUMMARY =====");

        System.out.println("Total dataset: " + total);

        System.out.println("Epochs: " + EPOCHS);

        System.out.println("Learning rate: " + LEARNING_RATE);

        System.out.println("Best validation loss: "
                + bestValidationLoss);

        System.out.println("Model saved at: "
                + modelFile.getAbsolutePath());

        System.out.println("\nTraining and evaluation complete.");
    }

    // =============================================
    // IMAGE PREPROCESSING
    // =============================================

    private static double[] convertToPixels(
            BufferedImage image) {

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

    // =============================================
    // DIGIT SAMPLE CLASS
    // =============================================

    private static class DigitSample {

        final double[] pixels;

        final int label;

        DigitSample(double[] pixels, int label) {

            this.pixels = pixels;

            this.label = label;
        }
    }
}
