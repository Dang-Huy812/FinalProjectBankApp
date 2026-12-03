package com.example.finalprojectbankapp.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.graphics.Rect;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;

public class FaceImageProcessor {

    public static final int MAX_IMAGE_SIDE = 480;
    public static final int TARGET_BYTES = 100 * 1024;
    public static final double BLUR_THRESHOLD = 30.0;
    public static final String CACHE_FILE_NAME = "face_capture.jpg";

    private static final float CROP_MARGIN_RATIO = 0.30f;

    private FaceImageProcessor() {
    }

    public static Bitmap rotateBitmap(Bitmap source, int rotationDegrees) {
        if (rotationDegrees == 0) {
            return source;
        }

        Matrix matrix = new Matrix();
        matrix.postRotate(rotationDegrees);

        return Bitmap.createBitmap(
                source, 0, 0, source.getWidth(), source.getHeight(), matrix, true
        );
    }

    // Cắt vùng mặt, chừa thêm lề 30% mỗi phía, không vượt ra ngoài ảnh.
    public static Bitmap cropFace(Bitmap source, Rect faceBox) {
        int marginX = Math.round(faceBox.width() * CROP_MARGIN_RATIO);
        int marginY = Math.round(faceBox.height() * CROP_MARGIN_RATIO);

        int left = Math.max(0, faceBox.left - marginX);
        int top = Math.max(0, faceBox.top - marginY);
        int right = Math.min(source.getWidth(), faceBox.right + marginX);
        int bottom = Math.min(source.getHeight(), faceBox.bottom + marginY);

        int width = right - left;
        int height = bottom - top;

        if (width <= 0 || height <= 0) {
            return source;
        }

        return Bitmap.createBitmap(source, left, top, width, height);
    }

    public static Bitmap resizeToMaxSide(Bitmap source) {
        int largestSide = Math.max(source.getWidth(), source.getHeight());

        if (largestSide <= MAX_IMAGE_SIDE) {
            return source;
        }

        float scale = (float) MAX_IMAGE_SIDE / (float) largestSide;
        int newWidth = Math.round(source.getWidth() * scale);
        int newHeight = Math.round(source.getHeight() * scale);

        return Bitmap.createScaledBitmap(source, newWidth, newHeight, true);
    }

    // Nén JPEG, giảm dần chất lượng cho tới khi nhỏ hơn khoảng 100 KB.
    public static byte[] compressToJpeg(Bitmap bitmap) {
        int quality = 90;
        byte[] result = null;

        while (quality >= 40) {
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream);
            result = outputStream.toByteArray();

            if (result.length <= TARGET_BYTES) {
                return result;
            }

            quality = quality - 10;
        }

        return result;
    }

    // Độ nét = phương sai của Laplacian trên ảnh xám thu nhỏ. Càng lớn càng nét.
    public static double calculateSharpness(Bitmap bitmap) {
        int smallWidth = 128;
        int smallHeight = Math.max(
                3, Math.round(128.0f * bitmap.getHeight() / bitmap.getWidth())
        );

        Bitmap small = Bitmap.createScaledBitmap(
                bitmap, smallWidth, smallHeight, true
        );

        int[] pixels = new int[smallWidth * smallHeight];
        small.getPixels(pixels, 0, smallWidth, 0, 0, smallWidth, smallHeight);

        double[] gray = new double[pixels.length];

        for (int index = 0; index < pixels.length; index++) {
            int pixel = pixels[index];
            int red = (pixel >> 16) & 0xFF;
            int green = (pixel >> 8) & 0xFF;
            int blue = pixel & 0xFF;
            gray[index] = 0.299 * red + 0.587 * green + 0.114 * blue;
        }

        double sum = 0.0;
        double sumOfSquares = 0.0;
        int count = 0;

        for (int y = 1; y < smallHeight - 1; y++) {
            for (int x = 1; x < smallWidth - 1; x++) {
                int center = y * smallWidth + x;
                double laplacian = 4.0 * gray[center]
                        - gray[center - 1]
                        - gray[center + 1]
                        - gray[center - smallWidth]
                        - gray[center + smallWidth];

                sum = sum + laplacian;
                sumOfSquares = sumOfSquares + laplacian * laplacian;
                count++;
            }
        }

        if (count == 0) {
            return 0.0;
        }

        double mean = sum / count;
        return sumOfSquares / count - mean * mean;
    }

    public static File saveToCache(Context context, byte[] jpegBytes)
            throws IOException {
        File file = new File(context.getCacheDir(), CACHE_FILE_NAME);
        FileOutputStream outputStream = new FileOutputStream(file);

        try {
            outputStream.write(jpegBytes);
        } finally {
            outputStream.close();
        }

        return file;
    }

    public static byte[] readFile(File file) throws IOException {
        FileInputStream inputStream = new FileInputStream(file);
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

        try {
            byte[] buffer = new byte[4096];
            int readCount = inputStream.read(buffer);

            while (readCount != -1) {
                outputStream.write(buffer, 0, readCount);
                readCount = inputStream.read(buffer);
            }
        } finally {
            inputStream.close();
        }

        return outputStream.toByteArray();
    }
}