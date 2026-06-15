package com.bloodlink.util;

import com.bloodlink.model.ActivityLog;
import com.bloodlink.model.BloodRequest;
import com.bloodlink.model.Donation;
import com.bloodlink.model.Donor;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.List;

/**
 * Utility class to export system records to standard CSV files.
 * Handles escaping and RFC 4180 format requirements.
 */
public class CSVExporter {

    /**
     * Exports a list of Donor profiles to a CSV file.
     *
     * @param donors the list of donors
     * @param file the destination file
     * @throws IOException if an I/O error occurs
     */
    public static void exportDonors(List<Donor> donors, File file) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            // Write Header
            writer.write("Donor ID,User ID,Full Name,Blood Group,Location,Phone,Available,Last Donation Date");
            writer.newLine();

            // Write Records
            for (Donor d : donors) {
                writer.write(d.getId() + ",");
                writer.write((d.getUserId() == null ? "" : d.getUserId()) + ",");
                writer.write(escapeCSV(d.getFullName()) + ",");
                writer.write(escapeCSV(d.getBloodGroup()) + ",");
                writer.write(escapeCSV(d.getLocation()) + ",");
                writer.write(escapeCSV(d.getPhone()) + ",");
                writer.write(d.isAvailabilityStatus() + ",");
                writer.write(d.getLastDonationDate() == null ? "" : d.getLastDonationDate().toString());
                writer.newLine();
            }
        }
    }

    /**
     * Exports a list of Blood Requests to a CSV file.
     *
     * @param requests the list of requests
     * @param file the destination file
     * @throws IOException if an I/O error occurs
     */
    public static void exportRequests(List<BloodRequest> requests, File file) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            // Write Header
            writer.write("Request ID,Seeker ID,Patient Name,Blood Group,Location,Urgency,Status,Requested At,Required Date");
            writer.newLine();

            for (BloodRequest r : requests) {
                writer.write(r.getId() + ",");
                writer.write(r.getSeekerId() + ",");
                writer.write(escapeCSV(r.getPatientName()) + ",");
                writer.write(escapeCSV(r.getBloodGroup()) + ",");
                writer.write(escapeCSV(r.getLocation()) + ",");
                writer.write(r.getUrgencyLevel().name() + ",");
                writer.write(r.getStatus().name() + ",");
                writer.write(r.getRequestedAt() == null ? "" : r.getRequestedAt().toString() + ",");
                writer.write(r.getRequiredDate() == null ? "" : r.getRequiredDate().toString());
                writer.newLine();
            }
        }
    }

    /**
     * Exports a list of Donations to a CSV file.
     *
     * @param donations the list of donations
     * @param file the destination file
     * @throws IOException if an I/O error occurs
     */
    public static void exportDonations(List<Donation> donations, File file) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            // Write Header
            writer.write("Donation ID,Donor ID,Request ID,Donation Date,Volume (ml),Verification Status");
            writer.newLine();

            for (Donation d : donations) {
                writer.write(d.getId() + ",");
                writer.write(d.getDonorId() + ",");
                writer.write((d.getBloodRequestId() == null ? "" : d.getBloodRequestId()) + ",");
                writer.write(d.getDonationDate() == null ? "" : d.getDonationDate().toString() + ",");
                writer.write(d.getVolumeMl() + ",");
                writer.write(d.getStatus().name());
                writer.newLine();
            }
        }
    }

    /**
     * Exports a list of system Activity Logs to a CSV file.
     *
     * @param logs the list of audit logs
     * @param file the destination file
     * @throws IOException if an I/O error occurs
     */
    public static void exportActivityLogs(List<ActivityLog> logs, File file) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            // Write Header
            writer.write("Log ID,Operator Username,Action Type,Description,Timestamp");
            writer.newLine();

            for (ActivityLog log : logs) {
                writer.write(log.getId() + ",");
                writer.write(escapeCSV(log.getUsername()) + ",");
                writer.write(escapeCSV(log.getActionType()) + ",");
                writer.write(escapeCSV(log.getDescription()) + ",");
                writer.write(log.getTimestamp() == null ? "" : log.getTimestamp().toString());
                writer.newLine();
            }
        }
    }

    /**
     * Escapes fields for standard CSV formatting.
     * Wraps in double quotes and escapes any existing double quotes.
     */
    private static String escapeCSV(String value) {
        if (value == null) {
            return "";
        }
        // If field contains comma, quote, or newline, escape and quote it
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
