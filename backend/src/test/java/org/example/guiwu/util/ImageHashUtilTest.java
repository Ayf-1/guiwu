package org.example.guiwu.util;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImageHashUtilTest {

    @Test
    void identicalImagesHaveZeroDistance() {
        long hashA = ImageHashUtil.hash(square(8));
        long hashB = ImageHashUtil.hash(square(8));

        assertEquals(0, ImageHashUtil.hammingDistance(hashA, hashB));
        assertEquals(1.0, ImageHashUtil.similarity(hashA, hashB), 1e-9);
    }

    @Test
    void smallShiftKeepsHashClose() {
        long base = ImageHashUtil.hash(square(8));
        long shifted = ImageHashUtil.hash(square(10));

        int distance = ImageHashUtil.hammingDistance(base, shifted);
        assertTrue(distance <= 14, "轻微位移后指纹应该仍然接近，实际距离=" + distance);
    }

    @Test
    void differentPatternIsFartherThanSimilarOne() {
        long base = ImageHashUtil.hash(square(8));
        long shifted = ImageHashUtil.hash(square(10));
        long stripes = ImageHashUtil.hash(stripes());

        int shiftedDistance = ImageHashUtil.hammingDistance(base, shifted);
        int stripesDistance = ImageHashUtil.hammingDistance(base, stripes);
        assertTrue(stripesDistance > shiftedDistance,
                "完全不同图案的距离应该更大：" + stripesDistance + " vs " + shiftedDistance);
    }

    @Test
    void hashFromBytesMatchesBufferedImage() throws IOException {
        BufferedImage image = square(8);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);

        assertEquals(ImageHashUtil.hash(image), ImageHashUtil.hash(output.toByteArray()));
    }

    @Test
    void similarityStaysInRange() {
        long hashA = ImageHashUtil.hash(square(8));
        long hashB = ImageHashUtil.hash(stripes());

        double similarity = ImageHashUtil.similarity(hashA, hashB);
        assertTrue(similarity >= 0 && similarity <= 1);
    }

    private BufferedImage square(int offset) {
        BufferedImage image = canvas();
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setColor(Color.BLACK);
            graphics.fillRect(offset, offset, 32, 32);
        } finally {
            graphics.dispose();
        }
        return image;
    }

    private BufferedImage stripes() {
        BufferedImage image = canvas();
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setColor(Color.BLACK);
            for (int x = 0; x < 64; x += 4) {
                graphics.fillRect(x, 0, 2, 64);
            }
        } finally {
            graphics.dispose();
        }
        return image;
    }

    private BufferedImage canvas() {
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, 64, 64);
        } finally {
            graphics.dispose();
        }
        return image;
    }
}
