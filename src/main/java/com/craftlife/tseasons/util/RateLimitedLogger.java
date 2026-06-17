package com.craftlife.tseasons.util;

import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Loga warnings repetidos no maximo uma vez por janela de tempo, por chave.
 * Evita poluir o console quando algo continua errado verificacao apos
 * verificacao (ex: placeholder retornando vazio).
 */
public class RateLimitedLogger {

    private final Logger logger;
    private final long windowMillis;
    private final Map<String, Long> lastEmitted = new HashMap<>();

    public RateLimitedLogger(Logger logger, long windowMillis) {
        this.logger = logger;
        this.windowMillis = windowMillis;
    }

    public synchronized void warn(String key, String message) {
        long now = System.currentTimeMillis();
        Long last = lastEmitted.get(key);
        if (last == null || (now - last) >= windowMillis) {
            logger.warning(message);
            lastEmitted.put(key, now);
        }
    }
}
