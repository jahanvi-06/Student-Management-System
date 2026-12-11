package com.sms.gateway.filter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/** One log line per request: the central record of who called what. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLoggingFilter implements WebFilter {

    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        long start = System.nanoTime();
        // beforeCommit sees the final status, including one set by the error handler
        exchange.getResponse().beforeCommit(() -> {
            log.info("{} {} from {} -> {} in {} ms",
                    exchange.getRequest().getMethod(),
                    exchange.getRequest().getPath().value(),
                    exchange.getRequest().getRemoteAddress(),
                    exchange.getResponse().getStatusCode(),
                    (System.nanoTime() - start) / 1_000_000);
            return Mono.empty();
        });
        return chain.filter(exchange);
    }
}
