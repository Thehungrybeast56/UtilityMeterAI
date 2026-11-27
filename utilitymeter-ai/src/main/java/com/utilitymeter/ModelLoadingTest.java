
package com.utilitymeter;

import java.util.List;

public class ModelLoadingTest {

    public static void main(String[] args) throws Exception {

        // Load one image to test the prediction.
        List<DigitDatasetLoader.DigitSample> dataset =
                DigitDatasetLoader.loadDataset("data/train.csv");

        DigitDatasetLoader.DigitSample sample = dataset.get(0);

        // Create the network, then restore its saved parameters.
        DigitNeuralNetwork model = new DigitNeuralNetwork();
        model.loadModel("model.txt");

        // Predict using the loaded model.
        int prediction = model.predict(sample.pixels());

        System.out.println("Actual digit: " + sample.label());
        System.out.println("Predicted digit: " + prediction);
        System.out.println("Model loading test completed.");
    }
}
