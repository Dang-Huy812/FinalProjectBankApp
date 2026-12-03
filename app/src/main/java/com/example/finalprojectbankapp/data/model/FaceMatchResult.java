package com.example.finalprojectbankapp.data.model;

public class FaceMatchResult {

    private final double similarity;
    private final boolean matched;

    public FaceMatchResult(double similarity, boolean matched) {
        this.similarity = similarity;
        this.matched = matched;
    }

    public double getSimilarity() {
        return this.similarity;
    }

    public boolean isMatched() {
        return this.matched;
    }
}