package pro.bakoai.apipvittransaction.utils;

import java.time.*;
import java.time.format.DateTimeFormatter;

public class DateUtils {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    /**
     * Convertit une date et une heure en LocalDateTime.
     *
     * @param dateStr La date au format yyyy-MM-dd
     * @param timeStr L'heure au format HH:mm:ss
     * @return LocalDateTime résultant, ou null si parsing échoue
     */
    public static LocalDateTime parseToDateTime(String dateStr, String timeStr) {
        try {
            LocalDate date = LocalDate.parse(dateStr, DATE_FORMATTER);
            LocalTime time = LocalTime.parse(timeStr, TIME_FORMATTER);
            return date.atTime(time);
        } catch (Exception e) {
            // Log ou gestion d’erreur selon ton besoin
            System.err.printf("Erreur lors du parsing de la date ou de l’heure : date=%s, time=%s, erreur=%s%n",
                    dateStr, timeStr, e.getMessage());
            return null;
        }
    }

    /**
     * Convertit un timestamp en millisecondes (String) en LocalDateTime.
     *
     * @param millisStr Le timestamp en millisecondes (ex: "1752170423108")
     * @return LocalDateTime correspondant à la date, ou null si erreur
     */
    public static LocalDateTime fromMillis(String millisStr) {
        try {
            long millis = Long.parseLong(millisStr);
            return Instant.ofEpochMilli(millis)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDateTime();
        } catch (NumberFormatException e) {
            System.err.println("Timestamp invalide : " + millisStr);
            return null;
        }
    }
}
