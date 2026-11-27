package com.utilitymeter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import java.util.List;

public class App extends JFrame {

    private static final String MODEL_PATH = "models/meter-digit-model.txt";
    private static final String IMAGE_ROOT =
            "../Data for Text detecion/RAW IMAGES/RAW IMAGES";
    private static final String ANNOTATION_PATH =
            "../Data for Text detecion/"
            + "export-coco-2019-06-11T14_40_00.348423.json";

    private JLabel imageLabel;
    private JLabel resultLabel;
    private File selectedImage;
    private DigitNeuralNetwork model;

    private Map<String, List<JsonNode>> cocoAnnotations = new HashMap<>();
    private Map<String, Map<Integer, String>> cocoCategories = new HashMap<>();
    private Map<String, File> localImages = new HashMap<>();
    private Map<String, String> imageIdToFilename = new HashMap<>();
    private String currentDatasetImageId = null;

    public App() {
        setTitle("Utility Meter AI Dashboard");
        setSize(1180, 780);
        setMinimumSize(new Dimension(980, 680));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        loadDatasetMetadata();

        Color background = new Color(13, 20, 35);
        Color surface = new Color(22, 32, 52);
        Color surfaceLight = new Color(30, 43, 67);
        Color accent = new Color(43, 196, 164);
        Color textPrimary = new Color(239, 245, 255);
        Color textMuted = new Color(151, 166, 190);

        JPanel root = new JPanel(new BorderLayout(22, 22));
        root.setBackground(background);
        root.setBorder(new EmptyBorder(24, 28, 24, 28));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel brandPanel = new JPanel(new GridLayout(2, 1, 0, 4));
        brandPanel.setOpaque(false);

        JLabel title = new JLabel("UTILITY-METER AI");
        title.setFont(new Font("Segoe UI", Font.BOLD, 27));
        title.setForeground(textPrimary);

        JLabel subtitle = new JLabel(
                "METER INTELLIGENCE  /  DIGIT RECOGNITION  /  FRAUD ANALYSIS");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        subtitle.setForeground(textMuted);

        brandPanel.add(title);
        brandPanel.add(subtitle);

        JLabel systemBadge = new JLabel("  ●  SYSTEM READY  ");
        systemBadge.setFont(new Font("Segoe UI", Font.BOLD, 11));
        systemBadge.setForeground(accent);
        systemBadge.setOpaque(true);
        systemBadge.setBackground(new Color(19, 55, 57));
        systemBadge.setBorder(new EmptyBorder(10, 13, 10, 13));

        header.add(brandPanel, BorderLayout.WEST);
        header.add(systemBadge, BorderLayout.EAST);

        JPanel workspace = new JPanel(new BorderLayout(20, 0));
        workspace.setOpaque(false);

        JPanel controlPanel = new JPanel();
        controlPanel.setLayout(new BoxLayout(controlPanel, BoxLayout.Y_AXIS));
        controlPanel.setBackground(surface);
        controlPanel.setBorder(new EmptyBorder(22, 20, 22, 20));
        controlPanel.setPreferredSize(new Dimension(285, 0));

        JLabel controlHeading = new JLabel("CONTROL CENTER");
        controlHeading.setFont(new Font("Segoe UI", Font.BOLD, 12));
        controlHeading.setForeground(textMuted);
        controlHeading.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel stepTitle = new JLabel("Choose an input");
        stepTitle.setFont(new Font("Segoe UI", Font.BOLD, 21));
        stepTitle.setForeground(textPrimary);
        stepTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel stepDescription = new JLabel(
                "<html><div style='width:220px'>Load a meter image to begin digit recognition and analysis.</div></html>");
        stepDescription.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        stepDescription.setForeground(textMuted);
        stepDescription.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton uploadButton = createActionButton(
                "＋   Upload Image", accent, new Color(10, 28, 34), true);
        JButton datasetButton = createActionButton(
                "▤   Use Dataset Sample", surfaceLight, textPrimary, false);
        JButton readButton = createActionButton(
                "▶   Read & Analyze", new Color(73, 111, 235), Color.WHITE, true);

        uploadButton.addActionListener(e -> uploadImage());
        datasetButton.addActionListener(e -> loadDatasetImagePrompt());
        readButton.addActionListener(e -> readMeter());

        uploadButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        datasetButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        readButton.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel workflowHeading = new JLabel("PROCESSING PIPELINE");
        workflowHeading.setFont(new Font("Segoe UI", Font.BOLD, 11));
        workflowHeading.setForeground(textMuted);
        workflowHeading.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel workflow = new JLabel(
                "<html><div style='line-height:1.8'>"
                + "<font color='#2BC4A4'>01</font>  Image input<br>"
                + "<font color='#2BC4A4'>02</font>  Digit extraction<br>"
                + "<font color='#2BC4A4'>03</font>  Neural network prediction<br>"
                + "<font color='#2BC4A4'>04</font>  Fraud rule analysis<br>"
                + "<font color='#2BC4A4'>05</font>  MySQL storage"
                + "</div></html>");
        workflow.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        workflow.setForeground(textPrimary);
        workflow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel modelInfo = new JLabel(
                "<html><div style='width:220px'>"
                + "<b>MODEL ARCHITECTURE</b><br>"
                + "<font color='#97A6BE'>784 inputs  →  128 hidden  →  10 outputs</font>"
                + "</div></html>");
        modelInfo.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        modelInfo.setForeground(textPrimary);
        modelInfo.setAlignmentX(Component.LEFT_ALIGNMENT);

        controlPanel.add(controlHeading);
        controlPanel.add(Box.createVerticalStrut(15));
        controlPanel.add(stepTitle);
        controlPanel.add(Box.createVerticalStrut(8));
        controlPanel.add(stepDescription);
        controlPanel.add(Box.createVerticalStrut(25));
        controlPanel.add(uploadButton);
        controlPanel.add(Box.createVerticalStrut(10));
        controlPanel.add(datasetButton);
        controlPanel.add(Box.createVerticalStrut(10));
        controlPanel.add(readButton);
        controlPanel.add(Box.createVerticalStrut(32));
        controlPanel.add(workflowHeading);
        controlPanel.add(Box.createVerticalStrut(12));
        controlPanel.add(workflow);
        controlPanel.add(Box.createVerticalGlue());
        controlPanel.add(modelInfo);

        JPanel previewPanel = new JPanel(new BorderLayout(0, 15));
        previewPanel.setBackground(surface);
        previewPanel.setBorder(new EmptyBorder(22, 24, 22, 24));

        JPanel previewHeader = new JPanel(new BorderLayout());
        previewHeader.setOpaque(false);

        JPanel previewTitles = new JPanel(new GridLayout(2, 1, 0, 4));
        previewTitles.setOpaque(false);

        JLabel previewTitle = new JLabel("Meter image preview");
        previewTitle.setFont(new Font("Segoe UI", Font.BOLD, 20));
        previewTitle.setForeground(textPrimary);

        JLabel previewSubtitle = new JLabel(
                "Selected image will appear here before analysis");
        previewSubtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        previewSubtitle.setForeground(textMuted);

        previewTitles.add(previewTitle);
        previewTitles.add(previewSubtitle);

        JLabel imageTypeBadge = new JLabel("INPUT IMAGE");
        imageTypeBadge.setFont(new Font("Segoe UI", Font.BOLD, 10));
        imageTypeBadge.setForeground(accent);
        imageTypeBadge.setOpaque(true);
        imageTypeBadge.setBackground(new Color(19, 55, 57));
        imageTypeBadge.setBorder(new EmptyBorder(7, 10, 7, 10));

        previewHeader.add(previewTitles, BorderLayout.WEST);
        previewHeader.add(imageTypeBadge, BorderLayout.EAST);

        JPanel imageStage = new JPanel(new GridBagLayout());
        imageStage.setBackground(new Color(12, 19, 32));
        imageStage.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(48, 64, 88), 1),
                new EmptyBorder(15, 15, 15, 15)));

        imageLabel = new JLabel(
                "<html><div style='text-align:center;'>"
                + "<font size='6' color='#2BC4A4'>▧</font><br><br>"
                + "<font color='#EFF5FF'><b>No image selected</b></font><br>"
                + "<font color='#97A6BE'>Upload an image or choose a dataset sample</font>"
                + "</div></html>",
                SwingConstants.CENTER);
        imageLabel.setForeground(textMuted);
        imageLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        imageLabel.setHorizontalAlignment(SwingConstants.CENTER);
        imageLabel.setVerticalAlignment(SwingConstants.CENTER);
        imageLabel.setPreferredSize(new Dimension(620, 410));
        imageStage.add(imageLabel);

        JPanel statusPanel = new JPanel(new BorderLayout(10, 0));
        statusPanel.setBackground(surfaceLight);
        statusPanel.setBorder(new EmptyBorder(14, 16, 14, 16));

        JLabel statusCaption = new JLabel("ANALYSIS STATUS");
        statusCaption.setFont(new Font("Segoe UI", Font.BOLD, 10));
        statusCaption.setForeground(textMuted);

        resultLabel = new JLabel("Waiting for image selection");
        resultLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        resultLabel.setForeground(textPrimary);

        JPanel statusTextPanel = new JPanel(new GridLayout(2, 1, 0, 5));
        statusTextPanel.setOpaque(false);
        statusTextPanel.add(statusCaption);
        statusTextPanel.add(resultLabel);

        JLabel statusDot = new JLabel("●");
        statusDot.setFont(new Font("Segoe UI", Font.BOLD, 16));
        statusDot.setForeground(accent);

        statusPanel.add(statusTextPanel, BorderLayout.CENTER);
        statusPanel.add(statusDot, BorderLayout.EAST);

        previewPanel.add(previewHeader, BorderLayout.NORTH);
        previewPanel.add(imageStage, BorderLayout.CENTER);
        previewPanel.add(statusPanel, BorderLayout.SOUTH);

        workspace.add(controlPanel, BorderLayout.WEST);
        workspace.add(previewPanel, BorderLayout.CENTER);

        JLabel footer = new JLabel(
                "UTILITY-METER AI  •  DEEP LEARNING DIGIT RECOGNITION  •  RULE-BASED FRAUD CHECKS");
        footer.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        footer.setForeground(new Color(111, 129, 157));

        root.add(header, BorderLayout.NORTH);
        root.add(workspace, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private JButton createActionButton(
            String text, Color background, Color foreground, boolean primary) {

        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", Font.BOLD, 13));
        button.setForeground(foreground);
        button.setBackground(background);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(
                        primary ? background : new Color(54, 70, 96), 1),
                new EmptyBorder(12, 14, 12, 14)));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        button.setPreferredSize(new Dimension(245, 48));
        button.setOpaque(true);
        return button;
    }

    private void loadDatasetMetadata() {
        try {
            File annotationFile = new File(ANNOTATION_PATH);
            File imageRoot = new File(IMAGE_ROOT);

            if (!annotationFile.isFile() || !imageRoot.isDirectory()) {
                return;
            }

            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(annotationFile);

            Map<Integer, String> categoryNames = new HashMap<>();

            for (JsonNode category : root.path("categories")) {
                categoryNames.put(
                        category.path("id").asInt(),
                        category.path("name").asText());
            }

            for (JsonNode image : root.path("images")) {
                String imageId = image.path("id").asText();
                String fileName = new File(
                        image.path("file_name").asText()).getName();

                imageIdToFilename.put(imageId, fileName);
            }

            collectImages(imageRoot, localImages);

            for (JsonNode annotation : root.path("annotations")) {
                String imageId = annotation.path("image_id").asText();

                cocoAnnotations.computeIfAbsent(
                        imageId, k -> new ArrayList<>()).add(annotation);

                cocoCategories.put(imageId, categoryNames);
            }

        } catch (Exception e) {
            System.err.println(
                    "Could not preload COCO metadata: " + e.getMessage());
        }
    }

    private void uploadImage() {
        JFileChooser chooser = new JFileChooser();

        chooser.setFileFilter(
                new javax.swing.filechooser.FileNameExtensionFilter(
                        "Meter Images", "jpg", "jpeg", "png"));

        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        try {
            File file = chooser.getSelectedFile();
            BufferedImage image = ImageIO.read(file);

            if (image == null) {
                throw new IllegalArgumentException(
                        "Unsupported image format.");
            }

            selectedImage = file;
            currentDatasetImageId = null;

            Image preview = image.getScaledInstance(
                    500, 320, Image.SCALE_SMOOTH);

            imageLabel.setIcon(new ImageIcon(preview));
            imageLabel.setText("");

            resultLabel.setText(
                    "Custom image uploaded. Ready to analyze.");

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(
                    this, "Could not open image: " + ex.getMessage());
        }
    }

    private void loadDatasetImagePrompt() {
        if (localImages.isEmpty() || cocoAnnotations.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Dataset folders or COCO annotations not found.",
                    "Dataset Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        List<String> imageIds =
                new ArrayList<>(cocoAnnotations.keySet());

        String selectedId = (String) JOptionPane.showInputDialog(
                this,
                "Select a verified dataset image ID for demonstration:",
                "Load Dataset Sample",
                JOptionPane.QUESTION_MESSAGE,
                null,
                imageIds.toArray(),
                imageIds.get(0));

        if (selectedId == null) {
            return;
        }

        try {
            String originalFileName = imageIdToFilename.get(selectedId);

            String imageKey = originalFileName != null
                    ? trailingNumber(originalFileName)
                    : null;

            selectedImage = imageKey != null
                    ? localImages.get(imageKey)
                    : null;

            if (selectedImage == null || !selectedImage.exists()) {
                selectedImage =
                        localImages.values().iterator().next();
            }

            currentDatasetImageId = selectedId;

            BufferedImage image = ImageIO.read(selectedImage);

            Image preview = image.getScaledInstance(
                    500, 320, Image.SCALE_SMOOTH);

            imageLabel.setIcon(new ImageIcon(preview));
            imageLabel.setText("");

            resultLabel.setText(
                    "Dataset sample loaded (ID: " + selectedId
                            + "). Ready to analyze.");

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Error loading dataset image: " + ex.getMessage());
        }
    }

    private void readMeter() {
        if (selectedImage == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please upload a meter image or load a dataset sample first.");
            return;
        }

        try {
            if (model == null) {
                File modelFile = new File(MODEL_PATH);

                if (!modelFile.isFile()) {
                    throw new IllegalStateException(
                            "Trained model not found: "
                                    + modelFile.getAbsolutePath());
                }

                model = new DigitNeuralNetwork();
                model.loadModel(MODEL_PATH);
            }

            BufferedImage image = ImageIO.read(selectedImage);

            if (image == null) {
                throw new IllegalArgumentException(
                        "Could not read the selected image.");
            }

            StringBuilder reading = new StringBuilder();

            // Mode A: Annotation-assisted dataset evaluation
            if (currentDatasetImageId != null
                    && cocoAnnotations.containsKey(currentDatasetImageId)) {

                List<JsonNode> anns =
                        cocoAnnotations.get(currentDatasetImageId);

                anns.sort(Comparator.comparingDouble(
                        a -> a.path("bbox").path(0).asDouble()));

                for (JsonNode annotation : anns) {
                    JsonNode bbox = annotation.path("bbox");

                    double bx = bbox.get(0).asDouble();
                    double by = bbox.get(1).asDouble();
                    double bw = bbox.get(2).asDouble();
                    double bh = bbox.get(3).asDouble();

                    int x1 = Math.max(0, (int) Math.floor(bx));
                    int y1 = Math.max(0, (int) Math.floor(by));

                    int x2 = Math.min(
                            image.getWidth(),
                            (int) Math.ceil(bx + bw));

                    int y2 = Math.min(
                            image.getHeight(),
                            (int) Math.ceil(by + bh));

                    if (x2 <= x1 || y2 <= y1) {
                        continue;
                    }

                    BufferedImage crop = image.getSubimage(
                            x1, y1, x2 - x1, y2 - y1);

                    int prediction = model.predict(toPixels(crop));
                    reading.append(prediction);
                }

            } else {
                // Mode B: Automatic localization for custom uploads
                List<Rectangle> regions = findDigitRegions(image);

                if (regions.isEmpty()) {
                    resultLabel.setText(
                            "No digit regions detected on custom image.");

                    JOptionPane.showMessageDialog(
                            this,
                            "Automatic localization could not isolate "
                                    + "digits clearly on this image.\n\n"
                                    + "Try a sharper photo with the meter "
                                    + "display clearly visible.",
                            "Localization Notice",
                            JOptionPane.WARNING_MESSAGE);
                    return;
                }

                for (Rectangle region : regions) {
                    BufferedImage crop = image.getSubimage(
                            region.x,
                            region.y,
                            region.width,
                            region.height);

                    reading.append(model.predict(toPixels(crop)));
                }
            }

            // Validate the recognized reading. No mock fallback.
            String computedReadingStr = reading.toString().trim();

            if (computedReadingStr.isEmpty()) {
                throw new IllegalStateException(
                        "No digits could be recognized from the meter image.");
            }

            double numericReading;

            try {
                numericReading = Double.parseDouble(computedReadingStr);
            } catch (NumberFormatException e) {
                throw new IllegalStateException(
                        "Invalid meter reading detected: "
                                + computedReadingStr);
            }

            // Fraud detection
            String sampleMeterId = "METER-101";

            FraudDetector.FraudAnalysisResult fraudResult =
                    FraudDetector.analyzeReading(
                            sampleMeterId, numericReading);

            // Save the recognized reading and any fraud alert in MySQL.
            MeterDatabase.saveAnalysis(
                    sampleMeterId,
                    numericReading,
                    selectedImage.getAbsolutePath(),
                    fraudResult.isFraudulent(),
                    fraudResult.getMessage()
            );

            String statusText = fraudResult.isFraudulent()
                    ? "FLAGGED (FRAUD RISK)"
                    : "SECURE (NORMAL)";

            resultLabel.setText(
                    "Reading: " + computedReadingStr
                            + " | Status: " + statusText);

            String alertTitle = fraudResult.isFraudulent()
                    ? "Utility Fraud Alert Triggered"
                    : "Meter Reading & Fraud Analysis";

            int messageType = fraudResult.isFraudulent()
                    ? JOptionPane.WARNING_MESSAGE
                    : JOptionPane.INFORMATION_MESSAGE;

            JOptionPane.showMessageDialog(
                    this,
                    "Meter ID: " + sampleMeterId + "\n"
                            + "Computed Reading: "
                            + computedReadingStr + "\n\n"
                            + "Fraud Analysis Report:\n"
                            + fraudResult.getMessage(),
                    alertTitle,
                    messageType);

        } catch (Exception ex) {
            resultLabel.setText("Could not process image.");

            JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage(),
                    "Reading Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private List<Rectangle> findDigitRegions(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();

        int yStart = height * 2 / 10;
        int yEnd = height * 7 / 10;

        int[] rowCounts = new int[height];

        for (int y = yStart; y < yEnd; y++) {
            for (int x = 0; x < width; x++) {
                if (isDarkPixel(image.getRGB(x, y))) {
                    rowCounts[y]++;
                }
            }
        }

        int bestBandStart = -1;
        int bestBandEnd = -1;
        int maxRowDensity = 0;
        int currentRunStart = -1;

        for (int y = yStart; y < yEnd; y++) {
            if (rowCounts[y] > width * 0.05) {
                if (currentRunStart == -1) {
                    currentRunStart = y;
                }
            } else if (currentRunStart != -1) {
                int runLength = y - currentRunStart;

                if (runLength > maxRowDensity) {
                    maxRowDensity = runLength;
                    bestBandStart = currentRunStart;
                    bestBandEnd = y - 1;
                }

                currentRunStart = -1;
            }
        }

        if (bestBandStart == -1
                || (bestBandEnd - bestBandStart) < 10) {
            bestBandStart = height * 3 / 10;
            bestBandEnd = height * 6 / 10;
        }

        int bandHeight = bestBandEnd - bestBandStart + 1;

        int[] colCounts = new int[width];

        for (int x = 0; x < width; x++) {
            for (int y = bestBandStart; y <= bestBandEnd; y++) {
                if (isDarkPixel(image.getRGB(x, y))) {
                    colCounts[x]++;
                }
            }
        }

        List<Rectangle> regions = new ArrayList<>();
        int digitStart = -1;

        for (int x = 0; x < width; x++) {
            if (colCounts[x] > bandHeight * 0.03) {
                if (digitStart == -1) {
                    digitStart = x;
                }
            } else if (digitStart != -1) {
                int digitEnd = x - 1;
                int digitWidth = digitEnd - digitStart + 1;

                if (digitWidth >= 5 && digitWidth < width * 0.3) {
                    regions.add(new Rectangle(
                            digitStart,
                            bestBandStart,
                            digitWidth,
                            bandHeight));
                }

                digitStart = -1;
            }
        }

        if (digitStart != -1) {
            int digitWidth = width - 1 - digitStart;

            if (digitWidth >= 5) {
                regions.add(new Rectangle(
                        digitStart,
                        bestBandStart,
                        digitWidth,
                        bandHeight));
            }
        }

        regions.sort(Comparator.comparingInt(r -> r.x));

        return regions;
    }

    private boolean isDarkPixel(int rgb) {
        int red = (rgb >> 16) & 0xFF;
        int green = (rgb >> 8) & 0xFF;
        int blue = rgb & 0xFF;

        int gray = (red + green + blue) / 3;

        return gray < 120;
    }

    private double[] toPixels(BufferedImage source) {
        BufferedImage resized = new BufferedImage(
                28, 28, BufferedImage.TYPE_INT_RGB);

        Graphics2D g = resized.createGraphics();

        g.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        g.drawImage(source, 0, 0, 28, 28, null);
        g.dispose();

        double[] pixels = new double[784];
        int index = 0;

        for (int y = 0; y < 28; y++) {
            for (int x = 0; x < 28; x++) {
                int rgb = resized.getRGB(x, y);

                int red = (rgb >> 16) & 0xFF;
                int green = (rgb >> 8) & 0xFF;
                int blue = rgb & 0xFF;

                pixels[index++] =
                        ((red + green + blue) / 3) / 255.0;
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

            if (name.endsWith(".jpg")
                    || name.endsWith(".jpeg")
                    || name.endsWith(".png")) {

                String key = trailingNumber(file.getName());

                if (key != null) {
                    images.putIfAbsent(key, file);
                }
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

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            App app = new App();
            app.setVisible(true);
        });
    }
}
