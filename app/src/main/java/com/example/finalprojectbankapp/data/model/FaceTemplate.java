package com.example.finalprojectbankapp.data.model;

import com.google.firebase.Timestamp;

import java.util.List;

public class FaceTemplate {

    public static final String EMBEDDING_MODEL_PENDING = "pending";
    public static final String EMBEDDING_MODEL_MOBILEFACENET = "mobilefacenet";

    private String imageBase64;
    private List<Double> embedding;
    private String embeddingModel;
    private String capturedBy;
    private Timestamp capturedAt;

    public FaceTemplate() {
    }

    public String getImageBase64() {
        return this.imageBase64;
    }

    public void setImageBase64(String imageBase64) {
        this.imageBase64 = imageBase64;
    }

    public List<Double> getEmbedding() {
        return this.embedding;
    }

    public void setEmbedding(List<Double> embedding) {
        this.embedding = embedding;
    }

    public String getEmbeddingModel() {
        return this.embeddingModel;
    }

    public void setEmbeddingModel(String embeddingModel) {
        this.embeddingModel = embeddingModel;
    }

    public String getCapturedBy() {
        return this.capturedBy;
    }

    public void setCapturedBy(String capturedBy) {
        this.capturedBy = capturedBy;
    }

    public Timestamp getCapturedAt() {
        return this.capturedAt;
    }

    public void setCapturedAt(Timestamp capturedAt) {
        this.capturedAt = capturedAt;
    }
}