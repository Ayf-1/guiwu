package org.example.guiwu.util;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * 图像感知哈希（pHash），纯 JDK 实现，不依赖外部服务。
 *
 * <p>流程：缩放到 32×32 灰度图 → 二维 DCT → 取左上 8×8 低频系数 →
 * 以中位数为阈值二值化 → 得到 64 位指纹。两张图片的汉明距离越小越相似。</p>
 */
public final class ImageHashUtil {

    private static final int SAMPLE_SIZE = 32;
    private static final int HASH_SIZE = 8;
    private static final int HASH_BITS = HASH_SIZE * HASH_SIZE;

    private ImageHashUtil() {
    }

    public static long hash(Path path) throws IOException {
        try (InputStream in = Files.newInputStream(path)) {
            return hash(in);
        }
    }

    public static long hash(byte[] bytes) throws IOException {
        try (InputStream in = new ByteArrayInputStream(bytes)) {
            return hash(in);
        }
    }

    public static long hash(InputStream inputStream) throws IOException {
        BufferedImage image = ImageIO.read(inputStream);
        if (image == null) {
            throw new IOException("无法解析图片内容");
        }
        return hash(image);
    }

    public static long hash(BufferedImage source) {
        double[][] gray = toGray(source);
        double[][] coefficients = dct2d(gray);

        double[] lowFrequency = new double[HASH_BITS];
        int index = 0;
        for (int y = 0; y < HASH_SIZE; y++) {
            for (int x = 0; x < HASH_SIZE; x++) {
                lowFrequency[index++] = coefficients[y][x];
            }
        }

        double median = median(lowFrequency);
        long hash = 0L;
        for (int i = 0; i < lowFrequency.length; i++) {
            if (lowFrequency[i] > median) {
                hash |= (1L << i);
            }
        }
        return hash;
    }

    /**
     * 汉明距离，范围 0–64。
     */
    public static int hammingDistance(long hashA, long hashB) {
        return Long.bitCount(hashA ^ hashB);
    }

    /**
     * 图像相似度，范围 0–1。
     */
    public static double similarity(long hashA, long hashB) {
        return 1.0 - hammingDistance(hashA, hashB) / (double) HASH_BITS;
    }

    private static double[][] toGray(BufferedImage source) {
        BufferedImage scaled = new BufferedImage(SAMPLE_SIZE, SAMPLE_SIZE, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = scaled.createGraphics();
        try {
            // 先铺白底，避免透明 PNG 被当成黑色
            graphics.setColor(java.awt.Color.WHITE);
            graphics.fillRect(0, 0, SAMPLE_SIZE, SAMPLE_SIZE);
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.drawImage(source, 0, 0, SAMPLE_SIZE, SAMPLE_SIZE, null);
        } finally {
            graphics.dispose();
        }

        double[][] gray = new double[SAMPLE_SIZE][SAMPLE_SIZE];
        for (int y = 0; y < SAMPLE_SIZE; y++) {
            for (int x = 0; x < SAMPLE_SIZE; x++) {
                int rgb = scaled.getRGB(x, y);
                int red = (rgb >> 16) & 0xFF;
                int green = (rgb >> 8) & 0xFF;
                int blue = rgb & 0xFF;
                gray[y][x] = 0.299 * red + 0.587 * green + 0.114 * blue;
            }
        }
        return gray;
    }

    /**
     * 可分离二维 DCT：先对每一行做一维 DCT，再对每一列做一维 DCT。
     */
    private static double[][] dct2d(double[][] input) {
        int size = input.length;
        double[][] rows = new double[size][size];
        for (int y = 0; y < size; y++) {
            rows[y] = dct1d(input[y]);
        }

        double[][] output = new double[size][size];
        for (int x = 0; x < size; x++) {
            double[] column = new double[size];
            for (int y = 0; y < size; y++) {
                column[y] = rows[y][x];
            }
            double[] transformed = dct1d(column);
            for (int y = 0; y < size; y++) {
                output[y][x] = transformed[y];
            }
        }
        return output;
    }

    private static double[] dct1d(double[] input) {
        int size = input.length;
        double[] output = new double[size];
        for (int u = 0; u < size; u++) {
            double sum = 0;
            for (int x = 0; x < size; x++) {
                sum += input[x] * Math.cos((2 * x + 1) * u * Math.PI / (2.0 * size));
            }
            double alpha = u == 0 ? Math.sqrt(1.0 / size) : Math.sqrt(2.0 / size);
            output[u] = alpha * sum;
        }
        return output;
    }

    private static double median(double[] values) {
        double[] copy = Arrays.copyOf(values, values.length);
        Arrays.sort(copy);
        int middle = copy.length / 2;
        if (copy.length % 2 == 0) {
            return (copy[middle - 1] + copy[middle]) / 2.0;
        }
        return copy[middle];
    }
}
