#!/bin/sh
# Builds the tool, runs every case and compares with the recorded output.
cd "$(dirname "$0")/.." || exit 1
rm -rf out && javac -d out src/*.java || exit 1
classes="$PWD/out"
work=$(mktemp -d)
passed=0
failed=0

for case in tests/cases/*/; do
    name=$(basename "$case")
    rm -rf "$work"/* && cp "$case"*.txt "$work"/
    references=$(cd "$work" && ls doc*.txt | sort -t c -k 2 -n)
    (cd "$work" && java -cp "$classes" PlagiarismDetector $references query.txt > console.txt)

    ok=1
    for expected in "$case"expected/*; do
        diff -q --strip-trailing-cr "$expected" "$work/$(basename "$expected")" >/dev/null 2>&1 || ok=0
    done
    if [ "$ok" = 1 ]; then
        passed=$((passed + 1))
    else
        failed=$((failed + 1))
        echo "FAIL $name"
    fi
done

rm -rf "$work"
echo "$passed passed, $failed failed"
[ "$failed" = 0 ]
