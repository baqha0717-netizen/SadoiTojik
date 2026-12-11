Additional Tajik voices: Firuz and Safarhuja
Source: user-supplied RHVoice tajik.zip, voice NVDA add-ons 4.0.1001.12.
The original acoustic model files and shared language data are preserved byte for byte.
Firuz voice.params changes beta from 0.4 to 0.0 to disable the postfilter
that produced unstable amplitudes and clipped PCM in the supplied model; its
original file is retained as Firuz-voice.params.original. SHA256.json records
the original supplied files; all other files retain those hashes.
Original manifest metadata and SHA256 file list are retained here.
No separate voice-license file was present in the supplied add-ons.
Existing Firdavs data from the previous release is preserved, not replaced by
the differently trained Firdavs model in this new archive.
The original Firdavs language and new voices' language differ in phonetic
features and FSTs, so they use separate data directories and engine instances
when switching bundles. Only one native engine is retained at a time.
Windows NVDA DLLs are not packaged for Android; previously validated Android RHVoice
JNI binaries are used without native changes. Application processing of Tajik symbols, emoji and
numeric expressions is shared by all three voices.

Sadoi Tojik 0.6.0 also reduces Safarhuja beta from 0.4 to 0.2.
Its original voice.params is retained in third_party/soft-profile-060.
The earlier SHA256 list records the supplied files, before profile edits.
