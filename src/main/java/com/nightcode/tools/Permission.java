package com.nightcode.tools;

import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Scanner;

@Component
@AllArgsConstructor
public class Permission {

    private final Scanner scanner;

    public boolean ask(String action) {

        // Hide invisible control characters, which could change what the terminal shows
        System.out.println(action.replaceAll("[\\p{Cc}&&[^\n\t]]", "?"));
        System.out.print("Allow? (y/n): ");

        if (!scanner.hasNextLine()) {
            return false;
        }

        String answer = scanner.nextLine().trim();

        return answer.equalsIgnoreCase("y");
    }
}
