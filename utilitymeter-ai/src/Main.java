package com.utilitymeter;

public class Main {

    public static void main(String[] args) {
        String csvPath = "data/train.csv";

        try {
            var dataset = loadDataset(csvPath);

            System.out.println("Rows loaded: " + dataset.size());

            if (!dataset.isEmpty()) {
                System.out.println("Pixels per image: "
                        + dataset.get(0).pixels().length);

                System.out.println("First label: "
                        + dataset.get(0).label());
            } else {
                System.out.println("The dataset is empty.");
            }

        } catch (Exception e) {
            System.err.println("Dataset loading failed: "
                    + e.getMessage());
            e.printStackTrace();
        }
    }

    
}