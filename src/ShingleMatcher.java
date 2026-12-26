import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// Finds runs of three or more words that appear in both documents
final class ShingleMatcher {
    private static final int SHINGLE_SIZE = 3;

    static ShingleDetails match(Document doc, Document query) {
        int n = doc.tokens.size();
        int m = query.tokens.size();
        if (n < SHINGLE_SIZE || m < SHINGLE_SIZE) {
            return new ShingleDetails(0, new ArrayList<>());
        }

        int[] bestLength = new int[n];
        int[] bestQueryStart = new int[n];
        Arrays.fill(bestQueryStart, -1);

        int[] next = new int[m + 1];
        int[] cur = new int[m + 1];

        for (int i = n - 1; i >= 0; i--) {
            Arrays.fill(cur, 0);
            for (int j = m - 1; j >= 0; j--) {
                if (doc.tokenHashes[i] == query.tokenHashes[j]
                        && doc.tokens.get(i).equals(query.tokens.get(j))) {
                    cur[j] = 1 + next[j + 1];
                    if (cur[j] > bestLength[i]) {
                        bestLength[i] = cur[j];
                        bestQueryStart[i] = j;
                    }
                }
            }
            int[] temp = next;
            next = cur;
            cur = temp;
        }

        int docShingleCount = n - SHINGLE_SIZE + 1;
        boolean[] matched = new boolean[docShingleCount];
        int[] matchedQueryStart = new int[docShingleCount];
        Arrays.fill(matchedQueryStart, -1);

        for (int d = 0; d < docShingleCount; d++) {
            if (bestLength[d] >= SHINGLE_SIZE) {
                matched[d] = true;
                matchedQueryStart[d] = bestQueryStart[d];
            }
        }

        List<ShingleMatch> matches = new ArrayList<>();
        boolean[] matchedWords = new boolean[n];

        int i = 0;
        while (i < docShingleCount) {
            if (!matched[i]) {
                i++;
                continue;
            }

            int runStart = i;
            int runEnd = i;
            int queryStart = matchedQueryStart[i];
            int previousQueryStart = queryStart;

            while (runEnd + 1 < docShingleCount && matched[runEnd + 1] && matchedQueryStart[runEnd + 1] == previousQueryStart + 1) {
                runEnd++;
                previousQueryStart = matchedQueryStart[runEnd];
            }

            int docWordStart = runStart;
            int docWordEnd = runEnd + SHINGLE_SIZE - 1;
            int queryWordStart = queryStart;
            int queryWordEnd = queryStart + (docWordEnd - docWordStart);

            if (queryWordEnd < m && sameWords(doc.tokens, docWordStart, query.tokens, queryWordStart, docWordEnd - docWordStart + 1)) {
                for (int p = docWordStart; p <= docWordEnd; p++) {
                    matchedWords[p] = true;
                }
                matches.add(new ShingleMatch(docWordStart, docWordEnd, queryWordStart, queryWordEnd,
                        joinWords(doc.tokens, docWordStart, docWordEnd)));
            } else {
                // Defensive fallback for repeated phrases with an ambiguous alignment. Never print a query range that is not exact.
                int dStart = runStart;
                while (dStart <= runEnd) {
                    if (matched[dStart]) {
                        int qStart = matchedQueryStart[dStart];
                        int dEnd = dStart + SHINGLE_SIZE - 1;
                        if (qStart >= 0 && qStart + SHINGLE_SIZE <= m
                                && sameWords(doc.tokens, dStart, query.tokens, qStart, SHINGLE_SIZE)) {
                            for (int p = dStart; p <= dEnd; p++) {
                                matchedWords[p] = true;
                            }
                            matches.add(new ShingleMatch(dStart, dEnd, qStart, qStart + SHINGLE_SIZE - 1,
                                    joinWords(doc.tokens, dStart, dEnd)));
                        }
                    }
                    dStart++;
                }
            }

            i = runEnd + 1;
        }

        int matchedWordsCount = 0;
        for (boolean value : matchedWords) {
            if (value) {
                matchedWordsCount++;
            }
        }
        return new ShingleDetails(matchedWordsCount, matches);
    }

    private static boolean sameWords(List<String> a, int aStart, List<String> b, int bStart, int length) {
        if (aStart < 0 || bStart < 0 || aStart + length > a.size() || bStart + length > b.size()) {
            return false;
        }
        for (int i = 0; i < length; i++) {
            if (!a.get(aStart + i).equals(b.get(bStart + i))) {
                return false;
            }
        }
        return true;
    }

    private static String joinWords(List<String> words, int start, int end) {
        StringBuilder sb = new StringBuilder();
        for (int i = start; i <= end; i++) {
            if (i > start) {
                sb.append(' ');
            }
            sb.append(words.get(i));
        }
        return sb.toString();
    }

    static final class ShingleDetails {
        final int matchedWords;
        final List<ShingleMatch> matches;

        ShingleDetails(int matchedWords, List<ShingleMatch> matches) {
            this.matchedWords = matchedWords;
            this.matches = matches;
        }
    }

    static final class ShingleMatch {
        final int docStart;
        final int docEnd;
        final int queryStart;
        final int queryEnd;
        final String text;

        ShingleMatch(int docStart, int docEnd, int queryStart, int queryEnd, String text) {
            this.docStart = docStart;
            this.docEnd = docEnd;
            this.queryStart = queryStart;
            this.queryEnd = queryEnd;
            this.text = text;
        }
    }
}
