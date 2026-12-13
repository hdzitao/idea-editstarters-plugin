package io.github.hdzitao.editstarters.initializr;

/**
 * 初始化异常
 *
 * @version 5.0.0
 */
public class InitializrException extends Exception {
    public InitializrException(String message) {
        super(message);
    }

    public InitializrException(String message, Throwable cause) {
        super(message, cause);
    }
}
