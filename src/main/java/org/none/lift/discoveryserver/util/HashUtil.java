// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package org.none.lift.discoveryserver.util;

import java.lang.reflect.Field;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class HashUtil {
    private HashUtil() {
    }

    public static String generateHash(Object obj) {
        if (obj == null) {
            throw new IllegalArgumentException("Object cannot be null");
        }

        String className = obj.getClass().getName();
        List<String> fieldValues = new ArrayList<>();

        // Reflection to access object fields
        for (Field field : obj.getClass().getDeclaredFields()) {
            field.setAccessible(true);
            try {
                Object value = field.get(obj);
                if (value != null) {
                    fieldValues.add(value.toString());
                }
            } catch (IllegalAccessException e) {
                // Handle potential access exceptions
                throw new RuntimeException("Error accessing field: " + field.getName(), e);
            }
        }

        Collections.sort(fieldValues); // Ensure consistent ordering

        StringBuilder sb = new StringBuilder();
        sb.append(className);
        sb.append(":");
        for (String value : fieldValues) {
            sb.append(value);
        }

        // Choose a suitable hashing algorithm (SHA-256 is commonly used)
        MessageDigest digest = null;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
        byte[] hashBytes = digest.digest(sb.toString().getBytes());

        // Convert byte array to hex string representation
        StringBuilder hexString = new StringBuilder();
        for (byte b : hashBytes) {
            hexString.append(String.format("%02x", b));
        }

        return hexString.toString();
    }
}
