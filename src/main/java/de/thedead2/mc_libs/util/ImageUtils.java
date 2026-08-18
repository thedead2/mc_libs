package de.thedead2.mc_libs.util;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;

public class ImageUtils {
    public static int[] getImageDimensions(File file) throws IOException {
        String name = file.getName().toLowerCase();

        if (name.endsWith(".tga")) {
            return getTgaDimensions(file);
        }
        if (name.endsWith(".psd")) {
            return getPsdDimensions(file);
        }
        if (name.endsWith(".pnm") || name.endsWith(".pbm") || name.endsWith(".pgm") || name.endsWith(".ppm")) {
            return getPnmDimensions(file);
        }
        if (name.endsWith(".hdr")) {
            return getRadianceHdrDimensions(file);
        }
        if (name.endsWith(".pic")) {
            try {
                return getRadianceHdrDimensions(file);
            } catch (IOException e) {
                return getSoftimagePicDimensions(file);
            }
        }

        try (ImageInputStream in = ImageIO.createImageInputStream(file)) {
            if (in != null) {
                Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
                if (readers.hasNext()) {
                    ImageReader reader = readers.next();
                    try {
                        reader.setInput(in);
                        return new int[]{ reader.getWidth(0), reader.getHeight(0) };
                    } finally {
                        reader.dispose();
                    }
                }
            }
        }

        throw new IOException("Unable to get image data of file " + file.getName());
    }

    // TGA-Header: width/height with Byte-Offset of 12 & 14 (Little Endian)
    private static int[] getTgaDimensions(File file) throws IOException {
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] header = new byte[18];
            if (fis.read(header) < 18) throw new IOException("Invalid TGA-Header");

            ByteBuffer bb = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN);
            int width = bb.getShort(12) & 0xFFFF;
            int height = bb.getShort(14) & 0xFFFF;
            return new int[]{ width, height };
        }
    }

    // PSD-Header: width/height with Byte-Offset of 14 & 18 (Big Endian)
    private static int[] getPsdDimensions(File file) throws IOException {
        try (DataInputStream dis = new DataInputStream(new FileInputStream(file))) {
            byte[] header = new byte[26];
            dis.readFully(header);

            ByteBuffer bb = ByteBuffer.wrap(header).order(ByteOrder.BIG_ENDIAN);
            int height = bb.getInt(14);
            int width = bb.getInt(18);
            return new int[]{ width, height };
        }
    }

    private static int[] getPnmDimensions(File file) throws IOException {
        try (FileInputStream fis = new FileInputStream(file)) {
            StringBuilder sb = new StringBuilder();
            int b;
            // read the first ~100 Bytes for ASCII-Header
            while ((b = fis.read()) != -1 && sb.length() < 100) {
                sb.append((char) b);
            }

            String content = sb.toString().replaceAll("#.*", "");
            String[] tokens = content.trim().split("\\s+");

            if (tokens.length >= 3) {
                int width = Integer.parseInt(tokens[1]);
                int height = Integer.parseInt(tokens[2]);
                return new int[]{ width, height };
            }
        }
        throw new IOException("Invalid PNM-Header");
    }

    private static int[] getSoftimagePicDimensions(File file) throws IOException {
        try (DataInputStream dis = new DataInputStream(new FileInputStream(file))) {
            int magic = dis.readInt();
            if (magic == 0x5380F634) {
                int width = dis.readUnsignedShort();
                int height = dis.readUnsignedShort();
                return new int[]{ width, height };
            }
        }
        throw new IOException("Invalid Softimage PIC Header");
    }

    private static int[] getRadianceHdrDimensions(File file) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.US_ASCII))) {
            String line;
            while ((line = reader.readLine()) != null) {
                // search for width/height like: "-Y 1080 +X 1920"
                if (line.contains("-Y") && line.contains("+X")) {
                    String[] parts = line.split("\\s+");
                    int height = 0;
                    int width = 0;
                    for (int i = 0; i < parts.length - 1; i++) {
                        if (parts[i].endsWith("Y")) height = Math.abs(Integer.parseInt(parts[i + 1]));
                        if (parts[i].endsWith("X")) width = Math.abs(Integer.parseInt(parts[i + 1]));
                    }
                    if (width > 0 && height > 0) {
                        return new int[]{ width, height };
                    }
                }
            }
        }
        throw new IOException("Radiance HDR Header couldn't be read.");
    }
}
