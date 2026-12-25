# Chord audio core

The audio core is deliberately separate from Compose screens.

## Pitch mapping

- `ChordAudioEngine.notesForChord` maps a selected fingering to every sounding physical string.
- `notesForCourse` returns the physical strings belonging to one course.
- `noteForPhysicalString` previews one physical string at a fret.
- Pitches come from the selected `TuningDefinition`, not the instrument's default pitch template.
- The tuning's A4 reference frequency is passed through to `PitchMath`.
- Paired courses remain physical-string aware: octave courses produce two pitches one octave apart; unison courses produce two pitches at the same pitch.

Indices are zero-based. Course indices follow ascending `StringCourseDefinition.order`; physical-string indices follow course order and then `orderInCourse`.

## Playback

`ChordAudioPlayer` synthesizes mono PCM at 44.1 kHz by default and plays it through one owned `AudioTrack`.

- `playChord`: all sounding physical strings in the selected fingering.
- `playCourse`: all physical strings in one course.
- `playPhysicalString`: one physical string, optionally fretted.
- `stop` / `close`: stop and release the current track.
- Starting another preview replaces the current preview.

The player is not yet wired to UI. A screen that adopts it must stop playback when leaving the screen and call `close()` when its owner is disposed. Device testing is still required for perceived tone, output level, latency and interruption behavior.
