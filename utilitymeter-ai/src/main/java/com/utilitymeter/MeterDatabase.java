
package com.utilitymeter;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

public class MeterDatabase {

    public static void saveAnalysis(
            String meterId,
            double reading,
            String imagePath,
            boolean fraudulent,
            String message) throws Exception {

        String meterSql =
                "INSERT IGNORE INTO meters (meter_id) VALUES (?)";

        String readingSql =
                "INSERT INTO meter_readings "
                + "(meter_id, reading_value, image_path) "
                + "VALUES (?, ?, ?)";

        String alertSql =
                "INSERT INTO fraud_alerts "
                + "(reading_id, meter_id, alert_type, "
                + "alert_message, severity) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                // Ensure meter exists
                try (PreparedStatement ps =
                             connection.prepareStatement(meterSql)) {
                    ps.setString(1, meterId);
                    ps.executeUpdate();
                }

                // Save meter reading
                int readingId;

                try (PreparedStatement ps =
                             connection.prepareStatement(
                                     readingSql,
                                     Statement.RETURN_GENERATED_KEYS)) {

                    ps.setString(1, meterId);
                    ps.setDouble(2, reading);
                    ps.setString(3, imagePath);
                    ps.executeUpdate();

                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new Exception(
                                    "Could not retrieve reading ID.");
                        }

                        readingId = keys.getInt(1);
                    }
                }

                // Save alert only when fraud is detected
                if (fraudulent) {
                    try (PreparedStatement ps =
                                 connection.prepareStatement(alertSql)) {

                        ps.setInt(1, readingId);
                        ps.setString(2, meterId);
                        ps.setString(3, "FRAUD_RISK");
                        ps.setString(4, message);
                        ps.setString(5, "HIGH");

                        ps.executeUpdate();
                    }
                }

                connection.commit();

                System.out.println(
                        "Meter reading saved successfully: " + reading);

                if (fraudulent) {
                    System.out.println(
                            "Fraud alert saved successfully.");
                }

            } catch (Exception e) {
                connection.rollback();
                throw e;
            }
        }
    }
}
