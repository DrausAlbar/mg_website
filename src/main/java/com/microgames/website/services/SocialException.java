package com.microgames.website.services;

/** Error de la sección social con un mensaje pensado para mostrarlo al usuario. */
public class SocialException extends RuntimeException {

    public SocialException(String message) {
        super(message);
    }
}
