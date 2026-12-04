package edu.cmu.cs214.walkup.receipts;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.regex.Pattern;

/**
 * Receipt files for the kiosk printers. After a booking the service writes a
 * receipt named after the request id. The printer next to the kiosk fetches
 * it with {@code GET /api/receipts/<file>}.
 *
 * <p>The directory comes from the {@code RECEIPT_DIR} environment variable and
 * defaults to {@code receipts} under the working directory. It is created at
 * startup.
 */
public final class Receipts {

    /** Environment variable naming the receipt directory. */
    public static final String DIR_VARIABLE = "RECEIPT_DIR";

    /** The only receipt names {@link #write} produces from service request ids. */
    private static final Pattern RECEIPT_NAME = Pattern.compile("wr-[0-9a-f]{8}\\.txt");

    private final String dir;

    /** Receipts kept in {@code dir}, which is created if it does not exist. */
    public Receipts(String dir) throws IOException {
        this.dir = dir;
        Files.createDirectories(Path.of(dir));
    }

    /** Receipts kept in {@code RECEIPT_DIR}, or in {@code receipts} if unset. */
    public static Receipts fromEnvironment() throws IOException {
        String configured = System.getenv(DIR_VARIABLE);
        return new Receipts(configured == null || configured.isBlank() ? "receipts" : configured);
    }

    /** Writes the receipt for one request and returns its file name. */
    public String write(String requestId, String text) throws IOException {
        String fileName = requestId + ".txt";
        Files.writeString(Paths.get(dir, fileName), text, StandardCharsets.UTF_8);
        return fileName;
    }

    /**
     * Reads the receipt file the printer asks for. Only names of the form
     * {@code wr-<8 hex>.txt} that resolve directly inside the receipt
     * directory are served; anything else is reported as not found.
     */
    public byte[] read(String fileName) throws IOException {
        if (fileName == null || !RECEIPT_NAME.matcher(fileName).matches()) {
            throw new NoSuchFileException(String.valueOf(fileName));
        }
        Path base = Paths.get(dir).toAbsolutePath().normalize();
        Path file = base.resolve(fileName).normalize();
        if (!base.equals(file.getParent())) {
            throw new NoSuchFileException(fileName);
        }
        return Files.readAllBytes(file);
    }
}
