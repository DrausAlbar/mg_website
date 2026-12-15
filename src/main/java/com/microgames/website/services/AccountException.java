package com.microgames.website.services;

import java.util.List;

/** Error de seguridad de la cuenta con mensajes pensados para mostrarlos al usuario. */
public class AccountException extends RuntimeException {

    private final List<String> messages;

    public AccountException(String message) {
        this(List.of(message));
    }

    public AccountException(List<String> messages) {
        super(String.join(" ", messages));
        this.messages = List.copyOf(messages);
    }

    public List<String> getMessages() {
        return messages;
    }
}
