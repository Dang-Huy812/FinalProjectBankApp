package com.example.finalprojectbankapp.util;

// So khớp hai vector đặc trưng bằng cosine similarity. Thuần Java nên kiểm thử được.
public class FaceMatcher {

    // Ngưỡng chấp nhận. PHẢI chỉnh theo thực nghiệm: xem Logcat tag "FaceMatch".
    public static final double MATCH_THRESHOLD = 0.75;

    private FaceMatcher() {
    }

    // Trả về giá trị trong [-1, 1]; trả về -1 nếu dữ liệu không hợp lệ.
    public static double cosineSimilarity(float[] first, float[] second) {
        if (first == null || second == null || first.length != second.length
                || first.length == 0) {
            return -1.0;
        }

        double dotProduct = 0.0;
        double firstSquares = 0.0;
        double secondSquares = 0.0;

        for (int index = 0; index < first.length; index++) {
            dotProduct = dotProduct + first[index] * second[index];
            firstSquares = firstSquares + first[index] * first[index];
            secondSquares = secondSquares + second[index] * second[index];
        }

        if (firstSquares == 0.0 || secondSquares == 0.0) {
            return -1.0;
        }

        return dotProduct / (Math.sqrt(firstSquares) * Math.sqrt(secondSquares));
    }

    public static boolean isMatch(double similarity) {
        return similarity >= MATCH_THRESHOLD;
    }
}