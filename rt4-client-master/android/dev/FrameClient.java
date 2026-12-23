import java.awt.image.BufferedImage;
import java.io.File;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.nio.channels.FileChannel;
import javax.imageio.ImageIO;

/** Reads the shim's shared frame file and writes the current frame to a PNG. */
public final class FrameClient {
    public static void main(String[] args) throws Exception {
        File frames = new File(args[0]);
        File out = new File(args[1]);
        try (RandomAccessFile raf = new RandomAccessFile(frames, "r")) {
            FileChannel ch = raf.getChannel();
            ByteBuffer header = ByteBuffer.allocate(16).order(ByteOrder.nativeOrder());
            ch.read(header, 0);
            header.flip();
            int seq = header.getInt();
            int w = header.getInt();
            int h = header.getInt();
            int magic = header.getInt();
            System.out.println("frames seq=" + seq + " " + w + "x" + h + " magic=0x" + Integer.toHexString(magic));
            int n = w * h;
            int count = 2 * n * 4 + 16;
            ByteBuffer data = ByteBuffer.allocate(count).order(ByteOrder.nativeOrder());
            ch.read(data, 0);
            data.flip();
            IntBuffer ints = data.asIntBuffer();
            int buf = seq == 0 ? 0 : (seq - 1) & 1;
            int[] pixels = new int[n];
            ints.position(4 + buf * n);
            ints.get(pixels);
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            img.setRGB(0, 0, w, h, pixels, 0, w);
            ImageIO.write(img, "png", out);
            int nonBlack = 0;
            for (int p : pixels) if ((p & 0xFFFFFF) != 0) nonBlack++;
            System.out.println("wrote " + out.getAbsolutePath() + " nonBlack=" + nonBlack);
        }
    }
}
