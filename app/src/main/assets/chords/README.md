# Bundled chord voicing data

The app includes offline guitar and ukulele voicing datasets from:

- https://github.com/tombatossals/chords-db
- Source files: `lib/guitar.json` and `lib/ukulele.json`
- License: MIT, copyright David Rubert (2016); see `CHORDS_DB_LICENSE.txt`.

The database stores string-by-string fret positions, finger numbers, barre metadata and the starting fret. The app checks each imported voicing against the selected chord formula before displaying it.

## Coverage and fallback

- Guitar: standard six-course tuning; the same six-course shapes can be displayed on a 12-string instrument when both strings in each course match the corresponding pitch class.
- Ukulele: standard high-G and low-G course pitch classes.
- Alternate guitar tunings, 7/8-string instruments and viola caipira are not represented by this source database. Those configurations continue to use the app's theory-based generator and are labeled as calculated positions, not curated diagrams.
- When a chord type is not present in the bundled database, the app falls back to the theory-based generator.

The datasets are bundled so the dictionary works offline and does not depend on a live website.
