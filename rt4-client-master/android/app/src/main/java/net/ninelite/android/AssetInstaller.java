package net.ninelite.android;

import android.content.Context;
import android.content.res.AssetManager;
import android.os.Build;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Unpacks the embedded OpenJDK 17 runtime (assets/jvm/jre-<abi>.zip), the 9Lite jars and the
 * client config into app-private storage on first launch. The embedded JVM dlopens
 * libjli/libjvm from this filesDir tree. The runtime is a plain ZIP so unpacking uses Android's
 * native inflate code instead of a slow Java XZ decoder.
 */
final class AssetInstaller {
    interface Progress {
        void onProgress(String message);
    }

    private AssetInstaller() {
    }

    static File ensureInstalled(Context ctx, Progress progress) throws IOException {
        File root = new File(ctx.getFilesDir(), "9lite");
        File jre = new File(root, "jre");
        File lib = new File(root, "lib");
        File run = new File(root, "run");
        File home = new File(root, "home");
        File tmp = new File(root, "tmp");

        AssetManager am = ctx.getAssets();
        String version = readAsset(am, "jvm/version").trim();
        String jreAsset = pickJreAsset(am);
        String key = version + " " + jreAsset;
        File marker = new File(root, ".installed");
        if (marker.isFile() && key.equals(readText(marker).trim())
                && new File(jre, "lib/libjli.so").isFile()
                && new File(lib, "9lite-android-shim.jar").isFile()) {
            return root;
        }

        deleteTree(jre);
        deleteTree(lib);
        deleteTree(run);
        root.mkdirs();
        home.mkdirs();
        tmp.mkdirs();
        if (ctx.getFilesDir().getUsableSpace() < 200L * 1024 * 1024) {
            throw new IOException("Not enough free storage to unpack the runtime (need about 200 MB)");
        }

        progress.onProgress("Unpacking Java runtime...");
        extractJre(am, jreAsset, jre, progress);
        progress.onProgress("Unpacking client files...");
        copyTree(am, "jvm/lib", lib);
        copyTree(am, "jvm/run", run);

        try (OutputStream out = new FileOutputStream(marker)) {
            out.write(key.getBytes("UTF-8"));
        }
        return root;
    }

    /** Pick the JRE archive for this device's CPU (assets contain one per ABI). */
    private static String pickJreAsset(AssetManager am) throws IOException {
        String[] entries = am.list("jvm");
        if (entries != null) {
            for (String abi : Build.SUPPORTED_ABIS) {
                String name = "jre-" + abi + ".zip";
                for (String e : entries) {
                    if (e.equals(name)) {
                        return "jvm/" + name;
                    }
                }
            }
        }
        throw new IOException("No Java runtime for this device ABI (" + Build.SUPPORTED_ABIS[0] + ")");
    }

    /** Unpack the staged JRE ZIP with Android's native ZIP inflater. */
    private static void extractJre(AssetManager am, String assetPath, File dstRoot, Progress progress)
            throws IOException {
        byte[] buf = new byte[64 * 1024];
        if (!dstRoot.mkdirs() && !dstRoot.isDirectory()) {
            throw new IOException("cannot create " + dstRoot);
        }
        int files = 0;
        try (InputStream raw = am.open(assetPath);
                ZipInputStream zip = new ZipInputStream(new BufferedInputStream(raw, 64 * 1024))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                String name = entry.getName();
                if (entry.isDirectory()) {
                    File dir = safeChild(dstRoot, name);
                    if (!dir.isDirectory() && !dir.mkdirs()) {
                        throw new IOException("cannot create " + dir);
                    }
                    continue;
                }
                File out = safeChild(dstRoot, name);
                File parent = out.getParentFile();
                if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
                    throw new IOException("cannot create " + parent);
                }
                try (OutputStream os = new FileOutputStream(out)) {
                    int n;
                    while ((n = zip.read(buf)) > 0) {
                        os.write(buf, 0, n);
                    }
                }
                files++;
                progress.onProgress("Unpacking Java runtime... (" + files + " files)");
            }
        }
        if (files == 0) {
            throw new IOException("runtime archive " + assetPath + " is empty");
        }
    }

    private static File safeChild(File root, String name) throws IOException {
        String n = name;
        while (n.startsWith("./")) {
            n = n.substring(2);
        }
        if (n.equals(".") || n.isEmpty()) {
            return root;
        }
        if (n.startsWith("/") || n.contains("..")) {
            throw new IOException("unsafe tar path: " + name);
        }
        return new File(root, n);
    }

    private static boolean readBlock(InputStream in, byte[] block) throws IOException {
        int off = 0;
        while (off < block.length) {
            int n = in.read(block, off, block.length - off);
            if (n < 0) {
                if (off == 0) {
                    return false;
                }
                throw new IOException("truncated tar header");
            }
            off += n;
        }
        return true;
    }

    private static void readFully(InputStream in, byte[] data, int off, int len) throws IOException {
        int got = 0;
        while (got < len) {
            int n = in.read(data, off + got, len - got);
            if (n < 0) {
                throw new IOException("unexpected end of archive");
            }
            got += n;
        }
    }

    private static void skipFully(InputStream in, long count) throws IOException {
        long left = count;
        byte[] scratch = null;
        while (left > 0) {
            long skipped = in.skip(left);
            if (skipped <= 0) {
                if (scratch == null) {
                    scratch = new byte[8192];
                }
                int n = in.read(scratch, 0, (int) Math.min(scratch.length, left));
                if (n < 0) {
                    throw new IOException("unexpected end of archive");
                }
                skipped = n;
            }
            left -= skipped;
        }
    }

    private static long parseOctal(byte[] hdr, int off, int len) {
        if ((hdr[off] & 0x80) != 0) {
            long v = 0;
            for (int i = off + 1; i < off + len; i++) {
                v = (v << 8) | (hdr[i] & 0xFF);
            }
            return v;
        }
        long v = 0;
        for (int i = off; i < off + len; i++) {
            int c = hdr[i] & 0xFF;
            if (c < '0' || c > '7') {
                continue;
            }
            v = (v << 3) | (c - '0');
        }
        return v;
    }

    private static String cString(byte[] hdr, int off, int len) throws IOException {
        int end = off;
        while (end < off + len && hdr[end] != 0) {
            end++;
        }
        return new String(hdr, off, end - off, "UTF-8");
    }

    private static void copyTree(AssetManager am, String src, File dst) throws IOException {
        String[] entries = am.list(src);
        if (entries == null || entries.length == 0) {
            copyAssetFile(am, src, dst);
            return;
        }
        if (!dst.isDirectory() && !dst.mkdirs()) {
            throw new IOException("cannot create directory " + dst);
        }
        for (String name : entries) {
            copyTree(am, src + "/" + name, new File(dst, name));
        }
    }

    private static void copyAssetFile(AssetManager am, String src, File dst) throws IOException {
        File parent = dst.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
            throw new IOException("cannot create directory " + parent);
        }
        try (InputStream in = am.open(src); OutputStream out = new FileOutputStream(dst)) {
            byte[] buf = new byte[64 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
        }
    }

    private static void deleteTree(File file) {
        if (!file.exists()) {
            return;
        }
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteTree(child);
            }
        }
        file.delete();
    }

    private static String readAsset(AssetManager am, String path) throws IOException {
        try (InputStream in = am.open(path)) {
            byte[] buf = new byte[256];
            int n = in.read(buf);
            return new String(buf, 0, Math.max(0, n), "UTF-8");
        }
    }

    private static String readText(File file) throws IOException {
        try (InputStream in = new java.io.FileInputStream(file)) {
            byte[] buf = new byte[256];
            int n = in.read(buf);
            return new String(buf, 0, Math.max(0, n), "UTF-8");
        }
    }
}
