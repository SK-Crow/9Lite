9Lite 1.2.0 - Windows x64
=========================

Run 9Lite.bat. It uses the bundled Java 11 runtime; no system Java is needed.

The first start creates %USERPROFILE%\.9lite and copies config.json and
xteas.json into it. Set NINE_LITE_DATA_DIR to use another data directory.

The bundled config points at the live 2009scape server. To use another
server, edit ip_management and ip_address in config.json in the data
directory.

Notes:
* HD rendering works on Windows with Java 15 or lower. This package bundles
  Java 11, so HD is supported.
* The local AI bot is not included in the Windows package (its model server
  is Linux only). All other features are the same as the Linux AppImage.
* Do not move 9Lite.bat out of this folder; it needs lib\ and jre\ beside it.

License: see doc\LICENSE and doc\THIRD_PARTY.md.
