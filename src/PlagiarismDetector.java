import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PlagiarismDetector {
    public static void main(String[] args) {
        if (args.length < 2) {
            System.err.println("Usage: java PlagiarismDetector <reference1.txt> [reference2.txt ...] <query.txt>");
            System.err.println("The last argument is the query document; all previous arguments are reference documents.");
            return;
        }

        try {
            List<Document> references = new ArrayList<>();
            for (int i = 0; i < args.length - 1; i++) {
                references.add(Document.read(Paths.get(args[i])));
            }
            Document query = Document.read(Paths.get(args[args.length - 1]));

            SimilarityMetrics.CorpusModel corpus = SimilarityMetrics.buildCorpusModel(references);
            List<Result> results = new ArrayList<>();

            for (Document reference : references) {
                Result result = compare(reference, query, corpus);
                results.add(result);
            }

            printConsoleResults(references, results);
            writeDetailedOutputs(results);
        } catch (IOException e) {
            System.err.println("Error reading/writing files: " + e.getMessage());
        } catch (RuntimeException e) {
            System.err.println("Error: " + e.getMessage());
        }
    }

    private static Result compare(Document reference, Document query, SimilarityMetrics.CorpusModel corpus) {
        ShingleMatcher.ShingleDetails shingleDetails = ShingleMatcher.match(reference, query);
        double shingleFraction = reference.tokens.isEmpty() ? 0.0 : shingleDetails.matchedWords / (double) reference.tokens.size();

        double jaccardFraction = SimilarityMetrics.jaccardIndex(reference.tokens, query.tokens);
        double cosine = SimilarityMetrics.cosineSimilarity(reference.tokens, query.tokens, corpus);
        cosine = Math.max(0.0, Math.min(1.0, cosine));

        double finalScore = 0.5 * shingleFraction + 0.3 * jaccardFraction + 0.2 * cosine;
        finalScore = Math.max(0.0, Math.min(1.0, finalScore));

        return new Result(reference, shingleFraction, jaccardFraction, cosine, finalScore, shingleDetails.matches);
    }

    private static void printConsoleResults(List<Document> references, List<Result> results) {
        for (int i = 0; i < references.size(); i++) {
            Result result = results.get(i);
            System.out.printf(Locale.ROOT, "%s : %.2f%%%n", displayName(references.get(i).path), result.finalScore * 100.0);
        }

        double max = Double.NEGATIVE_INFINITY;
        for (Result result : results) {
            max = Math.max(max, result.finalScore);
        }

        List<String> highest = new ArrayList<>();
        final double EPS = 1e-12;
        for (int i = 0; i < results.size(); i++) {
            if (Math.abs(results.get(i).finalScore - max) <= EPS) {
                highest.add(displayName(references.get(i).path));
            }
        }
        System.out.println("highest similarity with : " + String.join(", ", highest));
    }

    private static void writeDetailedOutputs(List<Result> results) throws IOException {
        for (int i = 0; i < results.size(); i++) {
            Result result = results.get(i);
            StringBuilder out = new StringBuilder();
            out.append(String.format(Locale.ROOT, "ShingleMatching = %.2f%%%n", result.shingleFraction * 100.0));
            out.append(String.format(Locale.ROOT, "JaccardIndex = %.2f%%%n", result.jaccardFraction * 100.0));
            out.append(String.format(Locale.ROOT, "CosineScore = %.2f%%%n", result.cosine * 100.0));

            int count = 1;
            for (ShingleMatcher.ShingleMatch match : result.matches) {
                out.append("shingle").append(count++)
                        .append(" = doc position (").append(match.docStart).append(" to ").append(match.docEnd)
                        .append("), query position (").append(match.queryStart).append(" to ").append(match.queryEnd)
                        .append("), text = ").append(match.text).append(System.lineSeparator());
            }

            Files.writeString(Paths.get("output" + (i + 1) + ".txt"), out.toString(),
                    StandardCharsets.UTF_8);
        }
    }

    private static String displayName(Path path) {
        Path fileName = path.getFileName();
        if (fileName == null) {
            return path.toString();
        }
        String name = fileName.toString();
        int dot = name.lastIndexOf('.');
        if (dot > 0) {
            return name.substring(0, dot);
        }
        return name;
    }

    private static final class Result {
        final Document reference;
        final double shingleFraction;
        final double jaccardFraction;
        final double cosine;
        final double finalScore;
        final List<ShingleMatcher.ShingleMatch> matches;

        Result(Document reference, double shingleFraction, double jaccardFraction, double cosine, double finalScore, List<ShingleMatcher.ShingleMatch> matches) {
            this.reference = reference;
            this.shingleFraction = shingleFraction;
            this.jaccardFraction = jaccardFraction;
            this.cosine = cosine;
            this.finalScore = finalScore;
            this.matches = matches;
        }
    }
}
