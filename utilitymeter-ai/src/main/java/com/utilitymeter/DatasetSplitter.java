
package com.utilitymeter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class DatasetSplitter {

    public static void main(String[] args) throws java.io.IOException {

        // Step 1: Load the dataset
        List<DigitDatasetLoader.DigitSample> dataset =
                DigitDatasetLoader.loadDataset("data/train.csv");

        // Step 2: Shuffle the dataset randomly
        Collections.shuffle(dataset, new Random(42));

        // Step 3: Calculate split sizes
        int total = dataset.size();

        int trainEnd = (int) (total * 0.70);
        int validationEnd = trainEnd + (int) (total * 0.15);

        // Step 4: Create three separate groups
        List<DigitDatasetLoader.DigitSample> training =
                new ArrayList<>(dataset.subList(0, trainEnd));

        List<DigitDatasetLoader.DigitSample> validation =
                new ArrayList<>(dataset.subList(trainEnd, validationEnd));

        List<DigitDatasetLoader.DigitSample> testing =
                new ArrayList<>(dataset.subList(validationEnd, total));

        // Step 5: Display the results
        System.out.println("Total images: " + total);
        System.out.println("Training images: " + training.size());
        System.out.println("Validation images: " + validation.size());
        System.out.println("Testing images: " + testing.size());
    }
}
