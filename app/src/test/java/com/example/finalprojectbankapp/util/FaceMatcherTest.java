package com.example.finalprojectbankapp.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FaceMatcherTest {

    @Test
    public void identicalVectorsHaveSimilarityOne() {
        float[] vector = new float[] {0.5f, -0.2f, 0.8f};
        assertEquals(1.0, FaceMatcher.cosineSimilarity(vector, vector), 0.000001);
    }

    @Test
    public void orthogonalVectorsHaveSimilarityZero() {
        float[] first = new float[] {1.0f, 0.0f};
        float[] second = new float[] {0.0f, 1.0f};
        assertEquals(0.0, FaceMatcher.cosineSimilarity(first, second), 0.000001);
    }

    @Test
    public void invalidInputReturnsMinusOne() {
        assertEquals(-1.0, FaceMatcher.cosineSimilarity(null, new float[] {1.0f}), 0.0);
        assertEquals(-1.0,
                FaceMatcher.cosineSimilarity(new float[] {1.0f}, new float[] {1.0f, 2.0f}), 0.0);
    }

    @Test
    public void thresholdDecidesMatch() {
        assertTrue(FaceMatcher.isMatch(FaceMatcher.MATCH_THRESHOLD));
        assertFalse(FaceMatcher.isMatch(FaceMatcher.MATCH_THRESHOLD - 0.01));
    }
}