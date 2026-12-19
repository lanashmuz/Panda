package Model;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;

/**
 * Saves completed game results to a CSV file. Validates the official CSV schema
 * and prevents duplicate game IDs.
 */
public class GameResultCsvWriter {

	private final Path filePath;

	/**
	 * Creates a writer for the specified CSV file.
	 *
	 * @param filePath destination file path
	 */
	public GameResultCsvWriter(Path filePath) {
		this.filePath = Objects.requireNonNull(filePath, "CSV file path cannot be null.");
	}

	/**
	 * Appends a completed game result to the CSV file. Creates the file and header
	 * if they do not exist. Rejects duplicate game IDs and invalid CSV histories.
	 *
	 * @param result completed game result
	 * @throws IOException if the file cannot be written, the history is invalid, or
	 *                     the ID already exists
	 */
	public void append(GameResult result) throws IOException {

		Objects.requireNonNull(result, "Game result cannot be null.");

		// Fully validate every stored record before touching the file.

		Set<Long> existingIds = readStoredGameIds();

		if (existingIds.contains(result.getGameId())) {
			throw new IOException("Game ID already exists: " + result.getGameId());
		}

		// The new result must also be representable in the official CSV format.
		int year = result.getTimestamp().getYear();
		if (year < 1 || year > 9999) {
			throw new IOException("Timestamp year is outside the four-digit calendar range.");
		}

		boolean newFile = Files.notExists(filePath) || Files.size(filePath) == 0;

		// Prepare the eight columns required by the official schema.
		List<String> columns = new ArrayList<>();

		columns.add(Long.toString(result.getGameId()));
		columns.add(result.getDifficulty());
		columns.add(GameResultCsvReader.TIMESTAMP_FORMAT.format(result.getTimestamp()));

		List<String> players = result.getRankedPlayerNames();

		for (int i = 0; i < 4; i++) {
			columns.add(i < players.size() ? escapeCsv(players.get(i)) : "");
		}

		columns.add(formatDuration(result.getDurationSeconds()));

		StringBuilder content = new StringBuilder();

		if (newFile) {
			content.append(GameResultCsvReader.HEADER).append('\n');
		} else if (!endsWithLineBreak()) {
			content.append('\n');
		}

		content.append(String.join(",", columns)).append('\n');

		// Only now create a missing directory and append the validated result.
		Path parent = filePath.toAbsolutePath().getParent();
		if (parent != null) {
			Files.createDirectories(parent);
		}
		Files.writeString(filePath, content, StandardCharsets.UTF_8, StandardOpenOption.CREATE,
				StandardOpenOption.APPEND);
	}
	
	/**
	 * Checks whether the CSV file ends with a line break.
	 *
	 * @return true if the file ends with a line break
	 * @throws IOException if the file cannot be read
	 */
	private boolean endsWithLineBreak() throws IOException {

	    try (SeekableByteChannel channel = Files.newByteChannel(
	            filePath, StandardOpenOption.READ)) {

	        long size = channel.size();

	        if (size == 0) {
	            return true;
	        }

	        ByteBuffer buffer = ByteBuffer.allocate(1);
	        channel.position(size - 1);

	        if (channel.read(buffer) != 1) {
	            throw new IOException("Cannot read the last CSV byte.");
	        }

	        buffer.flip();
	        byte lastByte = buffer.get();

	        return lastByte == '\n' || lastByte == '\r';
	    }
	}

	/**
	 * Finds the next available game ID from the CSV history. Uses the highest
	 * existing ID to preserve continuity across application restarts.
	 *
	 * @return the next game ID, starting at 1 for empty history
	 * @throws IOException if the history cannot be read or is invalid
	 */
	public long getNextGameId() throws IOException {

		Set<Long> existingIds = readStoredGameIds();

		long maxId = 0;

		for (long id : existingIds) {
			maxId = Math.max(maxId, id);
		}

		if (maxId == Long.MAX_VALUE) {
			throw new IOException("Cannot generate another game ID.");
		}

		return maxId + 1;
	}

	/**
	 * Uses the same full schema and value validation as the history reader.
	 * A malformed record anywhere in the file prevents ID allocation or append.
	 */
	private Set<Long> readStoredGameIds() throws IOException {
		Set<Long> ids = new HashSet<>();
		for (GameResult stored : new GameResultCsvReader(filePath).readAll()) {
			ids.add(stored.getGameId());
		}
		return ids;
	}

	/**
	 * Escapes characters that require quoting in CSV fields.
	 *
	 * @param value field value
	 * @return escaped CSV value
	 */
	private static String escapeCsv(String value) {

		if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {

			return "\"" + value.replace("\"", "\"\"") + "\"";
		}

		return value;
	}

	/**
	 * Formats elapsed seconds as HH:MM:SS.
	 *
	 * @param seconds game duration in seconds
	 * @return formatted duration
	 */
	private static String formatDuration(long seconds) {

		return String.format(Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, (seconds / 60) % 60, seconds % 60);
	}
}