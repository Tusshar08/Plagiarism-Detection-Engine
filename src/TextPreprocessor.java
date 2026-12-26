import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

// Lowercasing, punctuation and stop-word removal, rule-based lemmatization
final class TextPreprocessor {
    private static final String PUNCTUATION = "!\"#$%&'()*+,-./:;<=>?@[\\]^_`{|}~";
    private static final Set<String> STOPWORDS = buildStopwords();
    private static final Map<String, String> IRREGULAR_LEMMAS = buildIrregularLemmas();

    private static final Set<String> COMMON_E_DROPPING_STEMS = Set.of(
            "mak", "tak", "writ", "giv", "hav", "liv", "lov", "mov", "prov",
            "sav", "us", "com", "becom", "improv", "remov", "believ", "receiv",
            "notic", "reduc", "chang", "caus", "combin", "provid", "compar",
            "generat", "evaluat", "achiev", "increas", "decreas", "arrang", "measur",
            "clos", "rais", "creat", "shar");

    static List<String> preprocess(String raw) {
        String lower = raw.toLowerCase(Locale.ROOT);
        StringBuilder cleaned = new StringBuilder(lower.length());

        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            if (PUNCTUATION.indexOf(c) >= 0) {
                cleaned.append(' ');
            } else {
                cleaned.append(c);
            }
        }

        String cleanedText = cleaned.toString().trim();
        if (cleanedText.isEmpty()) {
            return new ArrayList<>();
        }

        String[] rawTokens = cleanedText.split("\\s+");
        List<String> result = new ArrayList<>(rawTokens.length);

        for (String token : rawTokens) {
            if (token.isEmpty() || STOPWORDS.contains(token)) {
                continue;
            }
            result.add(lemmatize(token));
        }
        return result;
    }

    private static String lemmatize(String word) {
        String irregular = IRREGULAR_LEMMAS.get(word);
        if (irregular != null) {
            return irregular;
        }

        int n = word.length();
        if (n <= 3) {
            return word;
        }

        if (word.endsWith("ies") && n > 4) {
            return word.substring(0, n - 3) + "y";
        }

        if (word.endsWith("ied") && n > 4) {
            return word.substring(0, n - 3) + "y";
        }

        if (word.endsWith("ed") && n > 4) {
            String stem = word.substring(0, n - 2);
            String candidate = undoConsonantDoubling(stem);
            if (COMMON_E_DROPPING_STEMS.contains(candidate)) {
                candidate += "e";
            }
            return candidate;
        }

        if (word.endsWith("ing") && n > 5) {
            String stem = word.substring(0, n - 3);
            String candidate = undoConsonantDoubling(stem);
            if (COMMON_E_DROPPING_STEMS.contains(candidate)) {
                candidate += "e";
            }
            return candidate;
        }

        if (word.endsWith("es") && n > 4) {
            String stem = word.substring(0, n - 2);
            if (stem.endsWith("s") || stem.endsWith("x") || stem.endsWith("z")
                    || stem.endsWith("ch") || stem.endsWith("sh") || stem.endsWith("o")) {
                return stem;
            }
            return word.substring(0, n - 1);
        }

        if (word.endsWith("s") && n > 3 && !word.endsWith("ss")) {
            return word.substring(0, n - 1);
        }

        return word;
    }

    private static String undoConsonantDoubling(String stem) {
        int n = stem.length();
        if (n >= 3) {
            char a = stem.charAt(n - 1);
            char b = stem.charAt(n - 2);
            if (a == b && isConsonant(a) && a != 'l' && a != 's' && a != 'z') {
                return stem.substring(0, n - 1);
            }
        }
        return stem;
    }

    private static boolean isConsonant(char c) {
        return "aeiou".indexOf(Character.toLowerCase(c)) < 0 && Character.isLetter(c);
    }

    private static Set<String> buildStopwords() {
        String words = """
                i me my myself we our ours ourselves you you're you've you'll you'd your yours yourself yourselves
                he him his himself she she's her hers herself it it's its itself they them their theirs themselves
                what which who whom this that that'll these those am is are was were be been being have has had having
                do does did doing a an the and but if or because as until while of at by for with about against between
                into through during before after above below to from up down in out on off over under again further then
                once here there when where why how all any both each few more most other some such no nor not only own
                same so than too very s t can will just don don't should should've now d ll m o re ve y ain aren aren't
                couldn couldn't didn didn't doesn doesn't hadn hadn't hasn hasn't haven haven't isn isn't ma mightn
                mightn't mustn mustn't needn needn't shan shan't shouldn't shouldn wasn't wasn weren weren't won won't wouldn wouldn't
                """;
        Set<String> set = new HashSet<>(Arrays.asList(words.trim().split("\\s+")));
        return Collections.unmodifiableSet(set);
    }

    private static Map<String, String> buildIrregularLemmas() {
        Map<String, String> m = new HashMap<>();
        addIrregular(m, "am", "be", "are", "is", "was", "were", "been", "being");
        addIrregular(m, "have", "has", "had", "having");
        addIrregular(m, "do", "does", "did", "doing");
        addIrregular(m, "go", "goes", "went", "gone", "going");
        addIrregular(m, "see", "saw", "seen", "seeing", "sees");
        addIrregular(m, "eat", "ate", "eaten", "eating", "eats");
        addIrregular(m, "run", "ran", "running", "runs");
        addIrregular(m, "write", "wrote", "written", "writing", "writes");
        addIrregular(m, "take", "took", "taken", "taking", "takes");
        addIrregular(m, "give", "gave", "given", "giving", "gives");
        addIrregular(m, "make", "made", "making", "makes");
        addIrregular(m, "come", "came", "coming", "comes");
        addIrregular(m, "become", "became", "becoming", "becomes");
        addIrregular(m, "get", "got", "gotten", "getting", "gets");
        addIrregular(m, "find", "found", "finding", "finds");
        addIrregular(m, "think", "thought", "thinking", "thinks");
        addIrregular(m, "know", "knew", "known", "knowing", "knows");
        addIrregular(m, "say", "said", "saying", "says");
        addIrregular(m, "tell", "told", "telling", "tells");
        addIrregular(m, "feel", "felt", "feeling", "feels");
        addIrregular(m, "leave", "left", "leaving", "leaves");
        addIrregular(m, "bring", "brought", "bringing", "brings");
        addIrregular(m, "buy", "bought", "buying", "buys");
        addIrregular(m, "teach", "taught", "teaching", "teaches");
        addIrregular(m, "catch", "caught", "catching", "catches");
        addIrregular(m, "read", "read", "reading", "reads");
        addIrregular(m, "keep", "kept", "keeping", "keeps");
        addIrregular(m, "sleep", "slept", "sleeping", "sleeps");
        addIrregular(m, "speak", "spoke", "spoken", "speaking", "speaks");
        addIrregular(m, "break", "broke", "broken", "breaking", "breaks");
        addIrregular(m, "choose", "chose", "chosen", "choosing", "chooses");
        addIrregular(m, "drive", "drove", "driven", "driving", "drives");
        addIrregular(m, "drink", "drank", "drunk", "drinking", "drinks");
        addIrregular(m, "fall", "fell", "fallen", "falling", "falls");
        addIrregular(m, "fly", "flew", "flown", "flying", "flies");
        addIrregular(m, "forget", "forgot", "forgotten", "forgetting", "forgets");
        addIrregular(m, "hear", "heard", "hearing", "hears");
        addIrregular(m, "hold", "held", "holding", "holds");
        addIrregular(m, "lose", "lost", "losing", "loses");
        addIrregular(m, "meet", "met", "meeting", "meets");
        addIrregular(m, "pay", "paid", "paying", "pays");
        addIrregular(m, "put", "put", "putting", "puts");
        addIrregular(m, "send", "sent", "sending", "sends");
        addIrregular(m, "sit", "sat", "sitting", "sits");
        addIrregular(m, "stand", "stood", "standing", "stands");
        addIrregular(m, "understand", "understood", "understanding", "understands");
        addIrregular(m, "win", "won", "winning", "wins");
        addIrregular(m, "begin", "began", "begun", "beginning", "begins");
        addIrregular(m, "be", "was", "were", "been", "being");
        addIrregular(m, "man", "men");
        addIrregular(m, "woman", "women");
        addIrregular(m, "child", "children");
        addIrregular(m, "person", "people");
        addIrregular(m, "mouse", "mice");
        addIrregular(m, "foot", "feet");
        addIrregular(m, "tooth", "teeth");
        addIrregular(m, "goose", "geese");
        return Collections.unmodifiableMap(m);
    }

    private static void addIrregular(Map<String, String> map, String lemma, String... forms) {
        map.put(lemma, lemma);
        for (String form : forms) {
            map.put(form, lemma);
        }
    }
}
