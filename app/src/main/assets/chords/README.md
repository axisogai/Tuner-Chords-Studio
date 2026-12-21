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

 
## Additional independently verified guitar shapes

The app also bundles the Fretwork guitar chord dataset:
- Source: https://github.com/sideprojectsforme-commits/fretwork-guitar-dataset
- Data: `data/chords.json` (219 chord records, 373 shapes)
- Licence: Creative Commons Attribution 4.0; attribution: “Guitar data from Fretwork, CC BY 4.0.”
- The publisher supplies a verification script; the dataset reports that all 373 shapes pass checks for chord tones, root, defining intervals and slash-bass notes.

Fretwork positions are stored as absolute fret numbers and are validated separately before display. Its dataset does not include individual finger numbers, so the app displays finger numbers only when a source provides them; verified barre geometry is retained. The bundled data works offline.

### Current app coverage

The bundled Fretwork file contains 373 shapes across 219 chord records. The app's current 25-formula catalog matches 156 of those records (294 shapes). The remaining 63 records / 79 shapes stay bundled but are not shown until their chord formulas are added to the app catalog.
