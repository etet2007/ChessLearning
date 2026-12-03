# Stockfish 19

Unmodified upstream source: https://github.com/official-stockfish/Stockfish/tree/sf_19
Downloaded source archive: https://codeload.github.com/official-stockfish/Stockfish/tar.gz/refs/tags/sf_19
License: GPLv3 or later; see stockfish/Copying.txt and stockfish/AUTHORS.

NNUE files are embedded in the executable and included under stockfish/src in the complete source release for reproducible builds. For a Git checkout, the build script fetches the networks via the upstream make net target. Their filenames encode the first 12 hexadecimal digits of their SHA-256 checksum; the upstream `make net` validates this. The network nn-1a298aa575a0.nnue was fetched from https://tests.stockfishchess.org/api/nn/nn-1a298aa575a0.nnue and SHA-256 validated; no model modifications.

Build with Android NDK r28: `ANDROID_NDK_HOME=/path/to/ndk scripts/build_stockfish.sh`. Two standalone PIE binaries are packaged as `libstockfish.so` in arm64-v8a and x86_64 nativeLibraryDir. Legacy native packaging extracts them to an executable app installation directory, avoiding executable files in writable app-data directories. They use statically linked libc++ and 16 KB max page alignment.

The app communicates over UCI pipes in separate bounded processes. The source distribution delivered alongside the APK contains the complete app, engine source, networks and build scripts. No source files are modified by the build.

Upgrade provenance (2026-10-10): source archive SHA-256 `519b653d0d1ffb96531d982ccbe5c6a19425e8388e0e3c2f70f34b424ab32d76`; NNUE SHA-256 `1a298aa575a085434d29027978dc36867fe9c5bcea9376654b7a8eba1e52dfc2`.
