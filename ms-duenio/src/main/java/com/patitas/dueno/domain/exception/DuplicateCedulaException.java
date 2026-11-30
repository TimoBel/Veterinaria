package com.patitas.dueno.domain.exception;

public class DuplicateCedulaException extends RuntimeException {

    public DuplicateCedulaException(String cedula) {
        super("Ya existe un duenio con la cedula " + cedula);
    }
}
