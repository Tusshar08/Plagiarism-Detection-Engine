import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Jaccard index, and cosine similarity of TF-IDF vectors built over the references
final class SimilarityMetrics {
    static CorpusModel buildCorpusModel(List<Document> references) {
        LinkedHashMap<String, Integer> indexByWord = new LinkedHashMap<>();
        List<Integer> dfList = new ArrayList<>();

        for (Document doc : references) {
            Set<String> seenInDoc = new HashSet<>();
            for (String word : doc.tokens) {
                if (!indexByWord.containsKey(word)) {
                    int idx = indexByWord.size();
                    indexByWord.put(word, idx);
                    dfList.add(0);
                }
                seenInDoc.add(word);
            }
            for (String word : seenInDoc) {
                int idx = indexByWord.get(word);
                dfList.set(idx, dfList.get(idx) + 1);
            }
        }

        int vocabularySize = indexByWord.size();
        double[] idf = new double[vocabularySize];
        int D = references.size();
        for (Map.Entry<String, Integer> entry : indexByWord.entrySet()) {
            int idx = entry.getValue();
            int df = dfList.get(idx);
            idf[idx] = (df == 0) ? 0.0 : Math.log((double) D / df);
        }

        return new CorpusModel(indexByWord, idf);
    }

    static double jaccardIndex(List<String> a, List<String> b) {
        if (a.isEmpty() && b.isEmpty()) {
            return 0.0;
        }

        Set<String> setA = new HashSet<>(a);
        Set<String> setB = new HashSet<>(b);

        Set<String> intersection = new HashSet<>(setA);
        intersection.retainAll(setB);

        Set<String> union = new HashSet<>(setA);
        union.addAll(setB);
        if (union.isEmpty()) {
            return 0.0;
        }
        return intersection.size() / (double) union.size();
    }

    static double cosineSimilarity(List<String> document, List<String> query, CorpusModel corpus) {
        if (document.isEmpty() || query.isEmpty() || corpus.vocabulary.isEmpty()) {
            return 0.0;
        }

        double[] docVector = tfIdfVector(document, corpus);
        double[] queryVector = tfIdfVector(query, corpus);

        double dot = 0.0;
        double normDoc = 0.0;
        double normQuery = 0.0;

        for (int i = 0; i < corpus.vocabulary.size(); i++) {
            dot += docVector[i] * queryVector[i];
            normDoc += docVector[i] * docVector[i];
            normQuery += queryVector[i] * queryVector[i];
        }

        double denominator = Math.sqrt(normDoc) * Math.sqrt(normQuery);
        if (denominator == 0.0) {
            return 0.0;
        }

        return dot / denominator;
    }

    private static double[] tfIdfVector(List<String> tokens, CorpusModel corpus) {
        double[] vector = new double[corpus.vocabulary.size()];
        if (tokens.isEmpty()) {
            return vector;
        }

        Map<Integer, Integer> counts = new HashMap<>();
        for (String token : tokens) {
            Integer idx = corpus.vocabulary.get(token);
            if (idx != null) {
                counts.put(idx, counts.getOrDefault(idx, 0) + 1);
            }
        }

        double totalWords = tokens.size();
        for (Map.Entry<Integer, Integer> entry : counts.entrySet()) {
            int idx = entry.getKey();
            double tf = entry.getValue() / totalWords;
            vector[idx] = tf * corpus.idf[idx];
        }
        return vector;
    }

    static final class CorpusModel {
        final LinkedHashMap<String, Integer> vocabulary;
        final double[] idf;

        CorpusModel(LinkedHashMap<String, Integer> vocabulary, double[] idf) {
            this.vocabulary = vocabulary;
            this.idf = idf;
        }
    }
}
