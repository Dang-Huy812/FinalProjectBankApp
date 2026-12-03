package com.example.finalprojectbankapp.util;

// Che bớt họ tên: "Nguyen Van An" -> "N***** V** A*".
public class NameMasker {

    private static final String UNKNOWN_NAME = "Khách hàng";

    private NameMasker() {
    }

    public static String mask(String fullName) {
        if (fullName == null) {
            return UNKNOWN_NAME;
        }

        String trimmedName = fullName.trim();
        if (trimmedName.isEmpty()) {
            return UNKNOWN_NAME;
        }

        String[] words = trimmedName.split("\\s+");
        StringBuilder stringBuilder = new StringBuilder();

        for (int wordIndex = 0; wordIndex < words.length; wordIndex++) {
            String word = words[wordIndex];

            if (wordIndex > 0) {
                stringBuilder.append(' ');
            }

            stringBuilder.append(word.charAt(0));

            for (int letterIndex = 1; letterIndex < word.length(); letterIndex++) {
                stringBuilder.append('*');
            }
        }

        return stringBuilder.toString();
    }
}