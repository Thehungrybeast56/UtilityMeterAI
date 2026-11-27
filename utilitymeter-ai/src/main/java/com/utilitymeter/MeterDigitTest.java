
package com.utilitymeter;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

public class MeterDigitTest {

    public static void main(String[] args) throws Exception {

        DigitNeuralNetwork model = new DigitNeuralNetwork();
        model.loadModel("models/meter-digit-model.txt");

        File imageFile = new File("dataset/digit_crops/0");

        File[] images = imageFile.listFiles(
                (dir, name) -> name.toLowerCase().endsWith(".png"));

        if (images == null || images.length == 0) {
            System.out.println("No digit images found in folder 0.");
            return;
        }

        int limit = Math.min(5, images.length);

        for (int i = 0; i < limit; i++) {

            BufferedImage image = ImageIO.read(images[i]);

            if (image == null
                    || image.getWidth() != 28
                    || image.getHeight() != 28) {
                System.out.println("Skipping invalid image.");
                continue;
            }

            double[] pixels = new double[784];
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

            int prediction = model.predict(pixels);

            System.out.println(
                    "Image: " + images[i].getName()
                    + " | Actual digit: 0"
                    + " | Predicted digit: " + prediction);
        }
    }
}
