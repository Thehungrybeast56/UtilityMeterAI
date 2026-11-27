
package com.utilitymeter;

import java.util.List;
import java.util.Random;
import java.io.BufferedWriter;
import java.io.BufferedReader;
import java.io.FileWriter;
import java.io.FileReader;
import java.io.IOException;

public class DigitNeuralNetwork {

    private static final int INPUT_SIZE = 784;
    private static final int HIDDEN_SIZE = 128;
    private static final int OUTPUT_SIZE = 10;

    private final double[][] hiddenWeights =
            new double[HIDDEN_SIZE][INPUT_SIZE];

    private final double[][] outputWeights =
            new double[OUTPUT_SIZE][HIDDEN_SIZE];

    private final double[] hiddenBiases =
            new double[HIDDEN_SIZE];

    private final double[] outputBiases =
            new double[OUTPUT_SIZE];

    private double[] lastHiddenOutputs;
    private double[] lastProbabilities;

    private final double[][] dHiddenWeights =
            new double[HIDDEN_SIZE][INPUT_SIZE];

    private final double[][] dOutputWeights =
            new double[OUTPUT_SIZE][HIDDEN_SIZE];

    private final double[] dHiddenBiases =
            new double[HIDDEN_SIZE];

    private final double[] dOutputBiases =
            new double[OUTPUT_SIZE];

    // Initialize the network with reproducible random weights.
    public DigitNeuralNetwork() {
        Random random = new Random(42);

        for (int neuron = 0; neuron < HIDDEN_SIZE; neuron++) {
            for (int pixel = 0; pixel < INPUT_SIZE; pixel++) {
                hiddenWeights[neuron][pixel] =
                        (random.nextDouble() - 0.5) * 0.1;
            }
        }

        for (int digit = 0; digit < OUTPUT_SIZE; digit++) {
            for (int neuron = 0; neuron < HIDDEN_SIZE; neuron++) {
                outputWeights[digit][neuron] =
                        (random.nextDouble() - 0.5) * 0.1;
            }
        }
    }

    // ReLU activation function.
    private double relu(double value) {
        return Math.max(0.0, value);
    }

    // Forward propagation.
    public double[] predictScores(double[] pixels) {
        if (pixels == null || pixels.length != INPUT_SIZE) {
            throw new IllegalArgumentException(
                    "Expected 784 pixel values.");
        }

        lastHiddenOutputs = new double[HIDDEN_SIZE];

        for (int neuron = 0; neuron < HIDDEN_SIZE; neuron++) {
            double sum = hiddenBiases[neuron];

            for (int pixel = 0; pixel < INPUT_SIZE; pixel++) {
                sum += pixels[pixel]
                        * hiddenWeights[neuron][pixel];
            }

            lastHiddenOutputs[neuron] = relu(sum);
        }

        double[] scores = new double[OUTPUT_SIZE];

        for (int digit = 0; digit < OUTPUT_SIZE; digit++) {
            double sum = outputBiases[digit];

            for (int neuron = 0; neuron < HIDDEN_SIZE; neuron++) {
                sum += lastHiddenOutputs[neuron]
                        * outputWeights[digit][neuron];
            }

            scores[digit] = sum;
        }

        return scores;
    }

    // Convert scores into probabilities using softmax.
    public double[] softmax(double[] scores) {
        if (scores == null || scores.length != OUTPUT_SIZE) {
            throw new IllegalArgumentException(
                    "Expected 10 output scores.");
        }

        double max = scores[0];

        for (double score : scores) {
            max = Math.max(max, score);
        }

        double[] probabilities = new double[OUTPUT_SIZE];
        double sum = 0.0;

        for (int i = 0; i < OUTPUT_SIZE; i++) {
            probabilities[i] = Math.exp(scores[i] - max);
            sum += probabilities[i];
        }

        for (int i = 0; i < OUTPUT_SIZE; i++) {
            probabilities[i] /= sum;
        }

        return probabilities;
    }

    // Calculate cross-entropy loss.
    public double crossEntropyLoss(
            double[] probabilities, int correctDigit) {

        if (correctDigit < 0 || correctDigit >= OUTPUT_SIZE) {
            throw new IllegalArgumentException(
                    "Correct digit must be between 0 and 9.");
        }

        return -Math.log(
                Math.max(probabilities[correctDigit], 1e-15));
    }

    // Backpropagation and stochastic gradient descent for one image.
    public void trainOne(
            double[] pixels, int correctDigit, double learningRate) {

        if (correctDigit < 0 || correctDigit >= OUTPUT_SIZE) {
            throw new IllegalArgumentException(
                    "Correct digit must be between 0 and 9.");
        }

        if (!(learningRate > 0.0)
                || !Double.isFinite(learningRate)) {
            throw new IllegalArgumentException(
                    "Learning rate must be positive and finite.");
        }

        // 1. Forward propagation.
        double[] scores = predictScores(pixels);
        lastProbabilities = softmax(scores);

        // 2. Calculate output-layer gradients.
        double[] outputGradients = new double[OUTPUT_SIZE];

        for (int digit = 0; digit < OUTPUT_SIZE; digit++) {
            double target = (digit == correctDigit) ? 1.0 : 0.0;

            outputGradients[digit] =
                    lastProbabilities[digit] - target;
        }

        // 3. Gradients for output weights and biases.
        for (int digit = 0; digit < OUTPUT_SIZE; digit++) {
            dOutputBiases[digit] = outputGradients[digit];

            for (int neuron = 0; neuron < HIDDEN_SIZE; neuron++) {
                dOutputWeights[digit][neuron] =
                        outputGradients[digit]
                                * lastHiddenOutputs[neuron];
            }
        }

        // 4. Propagate error back to the hidden layer.
        double[] hiddenGradients = new double[HIDDEN_SIZE];

        for (int neuron = 0; neuron < HIDDEN_SIZE; neuron++) {
            double error = 0.0;

            for (int digit = 0; digit < OUTPUT_SIZE; digit++) {
                error += outputWeights[digit][neuron]
                        * outputGradients[digit];
            }

            hiddenGradients[neuron] =
                    (lastHiddenOutputs[neuron] > 0.0)
                            ? error : 0.0;
        }

        // 5. Gradients for hidden weights and biases.
        for (int neuron = 0; neuron < HIDDEN_SIZE; neuron++) {
            dHiddenBiases[neuron] = hiddenGradients[neuron];

            for (int pixel = 0; pixel < INPUT_SIZE; pixel++) {
                dHiddenWeights[neuron][pixel] =
                        hiddenGradients[neuron] * pixels[pixel];
            }
        }

        // 6. Update output-layer parameters.
        for (int digit = 0; digit < OUTPUT_SIZE; digit++) {
            outputBiases[digit] -=
                    learningRate * dOutputBiases[digit];

            for (int neuron = 0; neuron < HIDDEN_SIZE; neuron++) {
                outputWeights[digit][neuron] -=
                        learningRate * dOutputWeights[digit][neuron];
            }
        }

        // 7. Update hidden-layer parameters.
        for (int neuron = 0; neuron < HIDDEN_SIZE; neuron++) {
            hiddenBiases[neuron] -=
                    learningRate * dHiddenBiases[neuron];

            for (int pixel = 0; pixel < INPUT_SIZE; pixel++) {
                hiddenWeights[neuron][pixel] -=
                        learningRate * dHiddenWeights[neuron][pixel];
            }
        }
    }

    // Predict the digit with the highest probability.
    public int predict(double[] pixels) {
        double[] probabilities = softmax(predictScores(pixels));
        int bestDigit = 0;

        for (int digit = 1; digit < OUTPUT_SIZE; digit++) {
            if (probabilities[digit] > probabilities[bestDigit]) {
                bestDigit = digit;
            }
        }

        return bestDigit;
    }

    // Save trained weights and biases.
    public void saveModel(String filePath) throws IOException {
        try (BufferedWriter writer =
                     new BufferedWriter(new FileWriter(filePath))) {

            // Hidden-layer weights.
            for (int i = 0; i < HIDDEN_SIZE; i++) {
                for (int j = 0; j < INPUT_SIZE; j++) {
                    writer.write(Double.toString(hiddenWeights[i][j]));
                    writer.write(",");
                }
                writer.newLine();
            }

            // Hidden-layer biases.
            for (int i = 0; i < HIDDEN_SIZE; i++) {
                writer.write(Double.toString(hiddenBiases[i]));
                writer.newLine();
            }

            // Output-layer weights.
            for (int i = 0; i < OUTPUT_SIZE; i++) {
                for (int j = 0; j < HIDDEN_SIZE; j++) {
                    writer.write(Double.toString(outputWeights[i][j]));
                    writer.write(",");
                }
                writer.newLine();
            }

            // Output-layer biases.
            for (int i = 0; i < OUTPUT_SIZE; i++) {
                writer.write(Double.toString(outputBiases[i]));
                writer.newLine();
            }
        }

        System.out.println("Model saved to: " + filePath);
    }

    // Restore trained weights and biases from a saved file.
    public void loadModel(String filePath) throws IOException {
        try (BufferedReader reader =
                     new BufferedReader(new FileReader(filePath))) {

            // Load hidden-layer weights.
            for (int i = 0; i < HIDDEN_SIZE; i++) {
                String line = reader.readLine();
                if (line == null) {
                    throw new IOException("Model file is incomplete.");
                }

                String[] values = line.split(",");

                if (values.length != INPUT_SIZE) {
                    throw new IOException(
                            "Invalid hidden-weight row: " + i);
                }

                for (int j = 0; j < INPUT_SIZE; j++) {
                    hiddenWeights[i][j] =
                            Double.parseDouble(values[j]);
                }
            }

            // Load hidden-layer biases.
            for (int i = 0; i < HIDDEN_SIZE; i++) {
                String line = reader.readLine();
                if (line == null) {
                    throw new IOException("Model file is incomplete.");
                }

                hiddenBiases[i] = Double.parseDouble(line);
            }

            // Load output-layer weights.
            for (int i = 0; i < OUTPUT_SIZE; i++) {
                String line = reader.readLine();
                if (line == null) {
                    throw new IOException("Model file is incomplete.");
                }

                String[] values = line.split(",");

                if (values.length != HIDDEN_SIZE) {
                    throw new IOException(
                            "Invalid output-weight row: " + i);
                }

                for (int j = 0; j < HIDDEN_SIZE; j++) {
                    outputWeights[i][j] =
                            Double.parseDouble(values[j]);
                }
            }

            // Load output-layer biases.
            for (int i = 0; i < OUTPUT_SIZE; i++) {
                String line = reader.readLine();
                if (line == null) {
                    throw new IOException("Model file is incomplete.");
                }

                outputBiases[i] = Double.parseDouble(line);
            }
        }

        System.out.println("Model loaded from: " + filePath);
    }

    // Standalone demonstration.
    public static void main(String[] args) throws Exception {
        List<DigitDatasetLoader.DigitSample> dataset =
                DigitDatasetLoader.loadDataset("data/train.csv");

        DigitDatasetLoader.DigitSample sample = dataset.get(0);
        DigitNeuralNetwork model = new DigitNeuralNetwork();

        double[] pixels = sample.pixels();
        int correctDigit = sample.label();

        double initialLoss = model.crossEntropyLoss(
                model.softmax(model.predictScores(pixels)),
                correctDigit);

        System.out.printf("Correct digit: %d%n", correctDigit);
        System.out.printf("Initial loss: %.6f%n", initialLoss);

        // Demonstration: train repeatedly on the same image.
        int steps = 100;
        double learningRate = 0.01;

        for (int step = 0; step < steps; step++) {
            model.trainOne(pixels, correctDigit, learningRate);
        }

        double finalLoss = model.crossEntropyLoss(
                model.softmax(model.predictScores(pixels)),
                correctDigit);

        System.out.printf("Final loss: %.6f%n", finalLoss);
        System.out.printf("Predicted digit: %d%n", model.predict(pixels));

        System.out.println(
                "Demonstration completed. Full-dataset training is next.");
    }
}






