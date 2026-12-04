package com.confhub.common.security;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Component
public class PasswordService {

    private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String LOWER = "abcdefghijkmnpqrstuvwxyz";
    private static final String DIGITS = "23456789";
    private static final String SPECIALS = "@#$%&*!";
    private static final int LENGTH = 12;

    private final SecureRandom random = new SecureRandom();
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public String generate() {
        List<Character> characters = new ArrayList<>(LENGTH);
        characters.add(randomChar(UPPER));
        characters.add(randomChar(LOWER));
        characters.add(randomChar(DIGITS));
        characters.add(randomChar(SPECIALS));

        String all = UPPER + LOWER + DIGITS + SPECIALS;
        while (characters.size() < LENGTH) {
            characters.add(randomChar(all));
        }
        Collections.shuffle(characters, random);

        StringBuilder password = new StringBuilder(LENGTH);
        for (char character : characters) {
            password.append(character);
        }
        return password.toString();
    }

    public String hash(String rawPassword) {
        return encoder.encode(rawPassword);
    }

    public boolean matches(String rawPassword, String passwordHash) {
        return encoder.matches(rawPassword, passwordHash);
    }

    private char randomChar(String source) {
        return source.charAt(random.nextInt(source.length()));
    }
}
