package org.ledanbio.shop.cart.model.exception;

public class CatalogUnavailableException extends RuntimeException {
    public CatalogUnavailableException(Throwable cause) {
        super("Catalog service is unavailable", cause);
    }
}
