# Aether

Bundled binary: **Aether v2.5.0** (`aether-android-arm64.tar.gz`), unmodified,
from <https://github.com/CluvexStudio/Aether/releases/tag/v2.5.0>.

- Source for this version: <https://github.com/CluvexStudio/Aether/tree/v2.5.0>
- Release archive: <https://github.com/CluvexStudio/Aether/releases/download/v2.5.0/aether-android-arm64.tar.gz>
- Release archive SHA-256: `24e5ada7cab528da4c876c6686c3b67f3500a70e4a146139f18a620800c12c5f`
- Bundled executable SHA-256: `116ba398d5fd83fd95732293a233ba5a5c25753620f1678ccbd096501cef72a1`

The executable is packaged as `TMessagesProj/jniLibs/arm64-v8a/libaether.so`
so Android extracts it into the app's native library directory and ExtraZeus
can launch it as an optional local SOCKS5 proxy on `127.0.0.1:1819`. ExtraZeus
only starts/stops the unmodified binary; it does not modify Aether. Aether is
a separate project by CluvexStudio and is not affiliated with ExtraZeus; the
Aether name and branding belong to its project.

Aether is licensed under the GNU Affero General Public License v3.0 only
(`AGPL-3.0-only`). The license text and third-party notices are bundled in the
APK under `assets/aether/` (`LICENSE`, `THIRD-PARTY-NOTICES.txt`, `NOTICE.txt`),
which also contains the corresponding-source offer for the bundled binary.
The same license text is kept in this directory as `LICENSE`.

Aether is a network proxy option only. It does not supply Telegram API
credentials and does not bypass Telegram login.
