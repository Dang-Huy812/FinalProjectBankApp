package com.example.finalprojectbankapp.util;

import android.graphics.Rect;

import com.google.mlkit.vision.face.Face;

import java.util.List;

// Kiểm tra chất lượng khuôn mặt do ML Kit phát hiện.
// Lưu ý: ML Kit chỉ PHÁT HIỆN mặt, không nhận diện danh tính.
public class FaceQualityChecker {

    public enum Result {
        NO_FACE,
        MULTIPLE_FACES,
        TOO_SMALL,
        NOT_FRONTAL,
        EYES_CLOSED,
        GOOD
    }

    public static final float MIN_FACE_WIDTH_RATIO = 0.30f;
    public static final float MAX_HEAD_ANGLE_DEGREES = 12.0f;
    public static final float EYE_OPEN_THRESHOLD = 0.5f;
    public static final float EYE_CLOSED_THRESHOLD = 0.2f;
    public static final float SMILE_THRESHOLD = 0.7f;

    public Result evaluate(List<Face> faces, int frameWidth, int frameHeight) {
        if (faces == null || faces.isEmpty()) {
            return Result.NO_FACE;
        }

        if (faces.size() > 1) {
            return Result.MULTIPLE_FACES;
        }

        Face face = faces.get(0);
        Rect box = face.getBoundingBox();

        float widthRatio = (float) box.width() / (float) frameWidth;

        if (widthRatio < MIN_FACE_WIDTH_RATIO) {
            return Result.TOO_SMALL;
        }

        float angleY = Math.abs(face.getHeadEulerAngleY());
        float angleZ = Math.abs(face.getHeadEulerAngleZ());

        if (angleY > MAX_HEAD_ANGLE_DEGREES || angleZ > MAX_HEAD_ANGLE_DEGREES) {
            return Result.NOT_FRONTAL;
        }

        if (!areEyesOpen(face)) {
            return Result.EYES_CLOSED;
        }

        return Result.GOOD;
    }

    public boolean areEyesOpen(Face face) {
        Float leftEye = face.getLeftEyeOpenProbability();
        Float rightEye = face.getRightEyeOpenProbability();

        if (leftEye == null || rightEye == null) {
            return false;
        }

        return leftEye.floatValue() >= EYE_OPEN_THRESHOLD
                && rightEye.floatValue() >= EYE_OPEN_THRESHOLD;
    }

    public boolean areEyesClosed(Face face) {
        Float leftEye = face.getLeftEyeOpenProbability();
        Float rightEye = face.getRightEyeOpenProbability();

        if (leftEye == null || rightEye == null) {
            return false;
        }

        return leftEye.floatValue() <= EYE_CLOSED_THRESHOLD
                && rightEye.floatValue() <= EYE_CLOSED_THRESHOLD;
    }

    public boolean isSmiling(Face face) {
        Float smiling = face.getSmilingProbability();

        if (smiling == null) {
            return false;
        }

        return smiling.floatValue() >= SMILE_THRESHOLD;
    }
}