# Plagiarism Detection Engine

A Java command-line tool that scores how much a query document overlaps with each document in a set of reference documents. It combines three signals, so that both copied passages and reordered wording raise the score.

| Signal | What it captures | Weight |
|---|---|---:|
| **Shingle matching** | Runs of three or more words that appear in the same order in both documents. Scored as the share of the reference's words covered by such runs | 0.5 |
| **Jaccard index** | Shared vocabulary, ignoring order | 0.3 |
| **Cosine similarity** | Angle between TF-IDF vectors built over the reference documents | 0.2 |

## How it works

1. **Preprocessing** ([`TextPreprocessor`](src/TextPreprocessor.java)): lowercase, replace punctuation with spaces, split on whitespace, drop English stop words, then reduce each word with rule-based lemmatization (plural, `-ing`, `-ed` and consonant-doubling rules plus a table of irregular forms).
2. **Hashing** ([`Document`](src/Document.java)): every word gets a polynomial hash (base 256, 55-bit prime modulus), so most unequal words are rejected with one integer comparison.
3. **Matching** ([`ShingleMatcher`](src/ShingleMatcher.java)): a dynamic-programming pass over the two word lists finds, for each position in the reference, the longest run also present in the query. Overlapping matches are merged into one.
4. **Vocabulary metrics** ([`SimilarityMetrics`](src/SimilarityMetrics.java)): Jaccard index and TF-IDF cosine similarity. Words that occur only in the query add no dimensions.

For a reference of `n` words and a query of `m` words, matching takes `O(n·m)` time and `O(n + m)` memory.

## Build and run

Requires JDK 15 or later.

```sh
javac -d out src/*.java
java -cp out PlagiarismDetector examples/doc1.txt examples/doc2.txt examples/doc3.txt examples/query.txt
```

The **last** argument is the query. All earlier arguments are references.

## Output

The console shows the combined score for each reference and the closest match:

```
doc1 : 48.63%
doc2 : 35.32%
doc3 : 0.00%
highest similarity with : doc1
```

For each reference `i`, the tool also writes `output<i>.txt` in the current directory with the component scores and every matched run. Positions are word indices after preprocessing. For `doc2` above:

```
ShingleMatching = 32.14%
JaccardIndex = 30.23%
CosineScore = 50.89%
shingle1 = doc position (5 to 7), query position (24 to 26), text = close processor cache
shingle2 = doc position (18 to 23), query position (27 to 32), text = good replacement policy improve hit rate
```

## Tests

```sh
sh tests/run_tests.sh
```

Runs 16 cases and compares the console output and report files with the recorded results. They cover empty and very short documents, stop-word-only input, reordered words, lemmatization, repeated phrases, tied scores and 1,000-word documents.

## Limitations

- It does not detect paraphrasing that replaces words with synonyms.
- The lemmatizer is rule-based, not a dictionary lemmatizer, and some words are cut short (`raises` becomes `rais`). Both documents are processed the same way, so matching still works.
- English only.
