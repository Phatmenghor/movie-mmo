package com.resourcestorage.shared.component;

import com.resourcestorage.shared.constant.MediaNames;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.text.Normalizer;
import java.util.Base64;
import java.util.Locale;

@Component
public class ProjectKeyGenerator {
    private static final int MAX_CODE_LENGTH = 32;

    private final SecureRandom random = new SecureRandom();

    public String generateCode(String name) {
        String code =
                Normalizer.normalize(name, Normalizer.Form.NFKD)
                        .replaceAll("\\p{M}+", "")
                        .toLowerCase(Locale.ROOT)
                        .replaceAll("[^a-z0-9]+", "-")
                        .replaceAll("^-|-$", "");

        if (code.isEmpty()) {
            return "project";
        }
        if (code.charAt(0) < 'a' || code.charAt(0) > 'z') {
            code = "p-" + code;
        }
        if (code.length() > MAX_CODE_LENGTH) {
            code = code.substring(0, MAX_CODE_LENGTH).replaceFirst("-$", "");
        }
        if (MediaNames.reservedProjectCode(code)) {
            code = "p-" + code;
        }
        return code;
    }

    public String generate() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return "sm_pk_" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public boolean isValidLength(String key) {
        return key != null
                && key.length() >= 32
                && key.length() <= 256
                && key.codePointCount(0, key.length()) <= 255;
    }
}
