package com.nightcode.cli;

import com.nightcode.agent.Conversation;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

import java.util.Scanner;

@Component
public class ChatShell {

    private final Conversation conversation;

    public ChatShell(Conversation conversation) {
        this.conversation = conversation;
    }

    public void start() {
        Scanner scanner = new Scanner(System.in);

        System.out.println("Welcome to NightCode. Type 'exit' to quit.");

        while (true) {
            System.out.print("> ");

            if (!scanner.hasNextLine()) break;

            String line = scanner.nextLine().trim();

            // 1. Exit condition
            if (line.equalsIgnoreCase("exit")) {
                System.out.println("Goodbye!");
                break;
            }

            if (line.isBlank()) {
                continue;
            }

            // 3. Send message to conversation
            try {
                String response = conversation.ask(line);
                System.out.println(response);

            } catch (RuntimeException e) {
                System.out.println("Error communicating with LLM: " + e.getMessage());
            }
        }
    }
}
