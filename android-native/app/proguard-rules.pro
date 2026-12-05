# Room, WorkManager, Ktor, OkHttp and kotlinx.serialization ship their own R8 rules.
# Add a rule here only for a crash that a release build proves.

# The PDF reader can decode JPEG 2000 images with an extra library we do not ship.
# CAS import reads only text, so that path never runs.
-dontwarn com.gemalto.jp2.JP2Decoder
