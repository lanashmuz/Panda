package Model;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Reads and validates completed game results from the official CSV history file.
 */
public class GameResultCsvReader {

    public static final String HEADER =
            "gameID,difficulty,timestamp(DD/MM/YYYY; HH:MM:SS),"
            + "1st_place_name,2nd_place_name,3rd_place_name,"
            + "4rd_place_name,game_duration(HH:MM:SS)";

    // Shared with the writer; strict resolution rejects impossible calendar dates.
    static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/uuuu;HH:mm:ss", Locale.ROOT)
                    .withResolverStyle(ResolverStyle.STRICT);

    private final Path filePath;

    public GameResultCsvReader(Path filePath) {
        this.filePath = Objects.requireNonNull(filePath, "CSV file path cannot be null.");
    }

    /**
     * Reads all stored game results from CSV.
     * Returns an empty list if the file does not exist or is empty.
     *
     * @throws IOException if the file cannot be read or violates the CSV schema
     */
    public List<GameResult> readAll() throws IOException {
        if (Files.notExists(filePath)) {
            return List.of();
        }
        if (!Files.isRegularFile(filePath)) {
            throw new IOException("CSV history is not a regular file.");
        }
        if (Files.size(filePath) == 0) {
            return List.of();
        }

        List<GameResult> results = new ArrayList<>();
        Set<Long> seenIds = new HashSet<>();

        try (BufferedReader reader = Files.newBufferedReader(filePath, StandardCharsets.UTF_8)) {
            String headerLine = reader.readLine();
            if (!HEADER.equals(headerLine)) {
                throw new IOException("CSV header does not match the expected schema.");
            }

            List<String> logicalRecords = readLogicalRecords(reader);

            for (String record : logicalRecords) {
                if (record.isBlank()) {
                    continue;
                }
                GameResult result = parseRecord(record, seenIds);
                results.add(result);
            }
        }

        return Collections.unmodifiableList(results);
    }

    private List<String> readLogicalRecords(BufferedReader reader) throws IOException {
        List<String> records = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean insideQuotes = false;
        String line;

        while ((line = reader.readLine()) != null) {
            if (current.length() > 0) {
                current.append('\n');
            }
            current.append(line);

            for (int i = 0; i < line.length(); i++) {
                if (line.charAt(i) == '"') {
                    if (insideQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        i++;
                    } else {
                        insideQuotes = !insideQuotes;
                    }
                }
            }

            if (!insideQuotes) {
                records.add(current.toString());
                current.setLength(0);
            }
        }

        if (insideQuotes) {
            throw new IOException("Unclosed quoted field in CSV history.");
        }

        return records;
    }

    private GameResult parseRecord(String record, Set<Long> seenIds) throws IOException {
        List<String> cols = splitCsvColumns(record);
        if (cols.size() != 8) {
            throw new IOException("Expected 8 CSV columns, found " + cols.size());
        }

        long gameId;
        try {
            gameId = Long.parseLong(cols.get(0).trim());
        } catch (NumberFormatException e) {
            throw new IOException("Invalid game ID: " + cols.get(0), e);
        }

        if (gameId <= 0 || !seenIds.add(gameId)) {
            throw new IOException("Invalid or duplicate game ID: " + gameId);
        }

        String difficulty = cols.get(1).trim();

        LocalDateTime timestamp;
        try {
            timestamp = LocalDateTime.parse(cols.get(2).trim(), TIMESTAMP_FORMAT);
            if (timestamp.getYear() < 1 || timestamp.getYear() > 9999) {
                throw new IOException("Timestamp year is outside the four-digit calendar range.");
            }
        } catch (DateTimeParseException e) {
            throw new IOException("Invalid timestamp format: " + cols.get(2), e);
        }

        List<String> rankedPlayers = new ArrayList<>();
        boolean foundEmptySlot = false;
        for (int i = 3; i <= 6; i++) {
            String name = cols.get(i);
            if (name == null || name.isBlank()) {
                foundEmptySlot = true;
            } else {
                if (foundEmptySlot) {
                    throw new IOException("Non-contiguous player rankings in CSV record " + gameId);
                }
                rankedPlayers.add(name);
            }
        }

        long durationSeconds = parseDuration(cols.get(7).trim());

        try {
            return new GameResult(gameId, difficulty, timestamp, rankedPlayers, durationSeconds);
        } catch (IllegalArgumentException e) {
            throw new IOException("Invalid game result data in CSV: " + e.getMessage(), e);
        }
    }

    private List<String> splitCsvColumns(String record) throws IOException {
        List<String> columns = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;
        boolean closedQuote = false;

        for (int i = 0; i < record.length(); i++) {
            char c = record.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < record.length() && record.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                        closedQuote = true;
                    }
                } else {
                    field.append(c);
                }
            } else {
                if (closedQuote && c != ',') {
                    throw new IOException("Unexpected character after closing CSV quote.");
                }
                if (c == '"') {
                    if (field.length() != 0) {
                        throw new IOException("Unexpected quote inside unquoted CSV field.");
                    }
                    inQuotes = true;
                } else if (c == ',') {
                    columns.add(field.toString());
                    field.setLength(0);
                    closedQuote = false;
                } else {
                    field.append(c);
                }
            }
        }

        if (inQuotes) {
            throw new IOException("Unclosed quote in CSV record.");
        }
        columns.add(field.toString());
        return columns;
    }

    private long parseDuration(String text) throws IOException {
        // Hours may grow beyond two digits; minutes and seconds must have two digits.
        if (!text.matches("[0-9]{2,}:[0-9]{2}:[0-9]{2}")) {
            throw new IOException("Invalid duration format: " + text);
        }
        String[] parts = text.split(":", -1);
        try {
            long hours = Long.parseLong(parts[0]);
            long minutes = Long.parseLong(parts[1]);
            long seconds = Long.parseLong(parts[2]);
            if (hours < 0 || minutes < 0 || minutes >= 60 || seconds < 0 || seconds >= 60) {
                throw new IOException("Out-of-range duration values: " + text);
            }
            return Math.addExact(Math.multiplyExact(hours, 3600),
                    minutes * 60 + seconds);
        } catch (NumberFormatException | ArithmeticException e) {
            throw new IOException("Duration exceeds the supported range: " + text, e);
        }
    }
}