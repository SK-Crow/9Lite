package rt4;

import org.openrs2.deob.annotation.OriginalArg;
import org.openrs2.deob.annotation.OriginalMember;
import org.openrs2.deob.annotation.Pc;

public final class Js5Compression {

	@OriginalMember(owner = "client!mf", name = "x", descriptor = "Lclient!ha;")
	public static final GzipDecompressor GZIP_DECOMPRESSOR = new GzipDecompressor();

	@OriginalMember(owner = "client!kf", name = "j", descriptor = "I")
	public static final int MAX_LENGTH = 0;

	/**
	 * 9Lite: the largest group this class will allocate for. No group in the
	 * cache comes close; a length above it is a garbage header, not data.
	 */
	private static final int MAX_GROUP_BYTES = 64 * 1024 * 1024;

	@OriginalMember(owner = "client!ml", name = "a", descriptor = "(B[B)[B")
	public static byte[] uncompress(@OriginalArg(1) byte[] in) {
		@Pc(17) Buffer buffer = new Buffer(in);
		@Pc(21) int type = buffer.g1();
		@Pc(25) int len = buffer.g4();
		// 9Lite: a group fetched with the wrong XTEA key decrypts to garbage, and the
		// bogus length in that garbage used to reach new byte[uncompressedLen]. The
		// resulting OutOfMemoryError is an Error, so it walked past the "would not
		// unpack" catch in Js5.unpackGroup and killed the game thread (crossing the
		// wilderness ditch). Bad lengths and bad stream headers now throw
		// RuntimeException, which that catch already turns into an empty file.
		if (type > 2 || len < 0 || len > MAX_GROUP_BYTES || len > in.length
				|| MAX_LENGTH != 0 && MAX_LENGTH < len) {
			throw new RuntimeException();
		} else if (type == 0) {
			@Pc(53) byte[] bytes = new byte[len];
			buffer.gdata(len, bytes);
			return bytes;
		} else {
			@Pc(65) int uncompressedLen = buffer.g4();
			if (uncompressedLen < 0 || uncompressedLen > MAX_GROUP_BYTES
					|| MAX_LENGTH != 0 && MAX_LENGTH < uncompressedLen) {
				throw new RuntimeException();
			}
			// The gzip magic is checked before the allocation: a wrong key is not
			// compressed data at all (these are the two bytes GzipDecompressor checks
			// itself). bzip2 gets no magic check here: the cache stores an archive
			// index as a bzip2 stream without the "BZh" file header, so checking for
			// that header rejected every bzip2 index and caused a JS5 rekey loop
			// (error_game_js5crc). Its length checks above are enough.
			if (type == 2 && (buffer.offset + 2 > in.length || in[buffer.offset] != 31
					|| in[buffer.offset + 1] != -117)) {
				throw new RuntimeException();
			}
			@Pc(85) byte[] out = new byte[uncompressedLen];
			if (type == 1) {
				Bzip2Decompressor.bunzip2(out, uncompressedLen, in, len);
			} else {
				GZIP_DECOMPRESSOR.decompress(out, buffer);
			}
			return out;
		}
	}
}
