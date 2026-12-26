import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

// A preprocessed document and the polynomial hash of each of its words
final class Document {
    private static final long P = 36_028_797_018_963_913L;
    private static final long B = 256L;

    final Path path;
    final List<String> tokens;
    final long[] tokenHashes;

    Document(Path path, List<String> tokens) {
        this.path = path;
        this.tokens = tokens;
        this.tokenHashes = new long[tokens.size()];
        for (int i = 0; i < tokens.size(); i++) {
            this.tokenHashes[i] = hashText(tokens.get(i));
        }
    }

    static Document read(Path path) throws IOException {
        if (!Files.exists(path)) {
            throw new IOException("File not found: " + path);
        }
        if (!Files.isRegularFile(path)) {
            throw new IOException("Not a regular file: " + path);
        }
        String raw = Files.readString(path, StandardCharsets.UTF_8);
        List<String> tokens = TextPreprocessor.preprocess(raw);
        return new Document(path, tokens);
    }

    private static long hashText(String text) {
        long hash = 0L;
        long power = 1L;

        for (int i = 0; i < text.length(); i++) {
            long ascii = text.charAt(i);
            long term = (power * ascii) % P;
            hash += term;
            if (hash >= P) {
                hash %= P;
            }
            power = (power * B) % P;
        }
        return hash;
    }
}
