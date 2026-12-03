package com.ua.sneakerstore.exception;

/** Виникає, коли запитана позиція каталогу не існує.
 * HTTP-відповідь формує GlobalExceptionHandler.
 */
public class SneakerNotFoundException extends RuntimeException {

    public SneakerNotFoundException(Long id) {
        super("Кросівки з id=" + id + " не знайдено");
    }
}
