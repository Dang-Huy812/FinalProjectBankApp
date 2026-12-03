package com.example.finalprojectbankapp.util;

import android.content.Context;
import android.graphics.Bitmap;

import org.tensorflow.lite.Interpreter;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

// Chuyển ảnh khuôn mặt thành vector đặc trưng 192 chiều bằng MobileFaceNet (TFLite).
// Model yêu cầu input [2,112,112,3] nên ta đưa cùng một ảnh vào cả 2 vị trí rồi lấy dòng đầu.
public class FaceEmbedder {

    public static final String MODEL_ASSET_NAME = "MobileFaceNet.tflite";
    public static final int INPUT_SIZE = 112;
    public static final int EMBEDDING_SIZE = 192;

    private static final int BATCH_SIZE = 2;

    private final Interpreter interpreter;

    public FaceEmbedder(Context context) throws IOException {
        byte[] modelBytes = readAsset(context, MODEL_ASSET_NAME);

        ByteBuffer modelBuffer = ByteBuffer.allocateDirect(modelBytes.length);
        modelBuffer.order(ByteOrder.nativeOrder());
        modelBuffer.put(modelBytes);
        modelBuffer.rewind();

        interpreter = new Interpreter(modelBuffer);
    }

    public float[] embed(Bitmap faceBitmap) {
        Bitmap scaledBitmap = Bitmap.createScaledBitmap(
                faceBitmap, INPUT_SIZE, INPUT_SIZE, true
        );

        int[] pixels = new int[INPUT_SIZE * INPUT_SIZE];
        scaledBitmap.getPixels(pixels, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE);

        float[][][][] input = new float[BATCH_SIZE][INPUT_SIZE][INPUT_SIZE][3];

        for (int y = 0; y < INPUT_SIZE; y++) {
            for (int x = 0; x < INPUT_SIZE; x++) {
                int pixel = pixels[y * INPUT_SIZE + x];

                float red = (((pixel >> 16) & 0xFF) - 127.5f) / 128.0f;
                float green = (((pixel >> 8) & 0xFF) - 127.5f) / 128.0f;
                float blue = ((pixel & 0xFF) - 127.5f) / 128.0f;

                for (int batchIndex = 0; batchIndex < BATCH_SIZE; batchIndex++) {
                    input[batchIndex][y][x][0] = red;
                    input[batchIndex][y][x][1] = green;
                    input[batchIndex][y][x][2] = blue;
                }
            }
        }

        float[][] output = new float[BATCH_SIZE][EMBEDDING_SIZE];
        interpreter.run(input, output);

        return normalize(output[0]);
    }

    public void close() {
        interpreter.close();
    }

    private float[] normalize(float[] vector) {
        double sumOfSquares = 0.0;

        for (int index = 0; index < vector.length; index++) {
            sumOfSquares = sumOfSquares + vector[index] * vector[index];
        }

        double length = Math.sqrt(sumOfSquares);

        if (length == 0.0) {
            return vector;
        }

        float[] result = new float[vector.length];

        for (int index = 0; index < vector.length; index++) {
            result[index] = (float) (vector[index] / length);
        }

        return result;
    }

    private byte[] readAsset(Context context, String assetName) throws IOException {
        InputStream inputStream = context.getAssets().open(assetName);
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

        try {
            byte[] buffer = new byte[8192];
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