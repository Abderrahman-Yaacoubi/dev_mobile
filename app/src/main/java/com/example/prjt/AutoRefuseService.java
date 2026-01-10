package com.example.prjt;

import android.database.Cursor;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Service to automatically refuse absences that don't have justification after 24 hours
 */
public class AutoRefuseService {

    private DBHelper db;

    public AutoRefuseService(DBHelper db) {
        this.db = db;
    }

    /**
     * Check all "En attente" absences and refuse those older than 24 hours
     * @return Number of absences auto-refused
     */
    public int checkAndRefuseExpiredAbsences() {
        int refusedCount = 0;

        try {
            // Get current date/time
            Date now = new Date();
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

            // Query all "En attente" absences
            Cursor cursor = db.getAbsencesByState("En attente");

            if (cursor != null && cursor.moveToFirst()) {
                do {
                    int absenceId = cursor.getInt(cursor.getColumnIndexOrThrow("id"));
                    String dateStr = cursor.getString(cursor.getColumnIndexOrThrow("date"));

                    try {
                        // Parse absence date
                        Date absenceDate = dateFormat.parse(dateStr);

                        if (absenceDate != null) {
                            // Calculate hours difference
                            long diffMillis = now.getTime() - absenceDate.getTime();
                            long diffHours = TimeUnit.MILLISECONDS.toHours(diffMillis);

                            // If more than 24 hours, refuse automatically
                            if (diffHours >= 24) {
                                boolean success = db.updateAbsenceState(absenceId, "Refusée");

                                if (success) {
                                    // Add justification note
                                    db.addAutoRefuseNote(absenceId,
                                            "Refusée automatiquement - Délai de 24h dépassé sans justification");
                                    refusedCount++;
                                }
                            }
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }

                } while (cursor.moveToNext());

                cursor.close();
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return refusedCount;
    }

    /**
     * Get hours remaining before auto-refusal for a specific absence
     * @param absenceDate Date of the absence
     * @return Hours remaining, or -1 if already expired
     */
    public static long getHoursRemaining(String absenceDate) {
        try {
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            Date date = dateFormat.parse(absenceDate);
            Date now = new Date();

            if (date != null) {
                long diffMillis = now.getTime() - date.getTime();
                long diffHours = TimeUnit.MILLISECONDS.toHours(diffMillis);

                long remaining = 24 - diffHours;
                return remaining > 0 ? remaining : -1;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return -1;
    }

    /**
     * Check if an absence has expired (more than 24 hours)
     */
    public static boolean isExpired(String absenceDate) {
        return getHoursRemaining(absenceDate) < 0;
    }
}