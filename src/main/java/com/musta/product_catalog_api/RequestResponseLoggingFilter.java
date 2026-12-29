package com.musta.product_catalog_api;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class RequestResponseLoggingFilter implements Filter {

    private static final Logger logger = LoggerFactory.getLogger(RequestResponseLoggingFilter.class);

    @Override
    public void doFilter(ServletRequest servletRequest,
                        ServletResponse servletResponse,
                        FilterChain filterChain) throws IOException, ServletException {

        HttpServletRequest httpServletRequest = (HttpServletRequest) servletRequest;
        HttpServletResponse httpServletResponse = (HttpServletResponse) servletResponse;

        String method = httpServletRequest.getMethod();
        String path = httpServletRequest.getRequestURI();
        String query = httpServletRequest.getQueryString();

        long startTime = System.currentTimeMillis();

        logger.info("Incoming request - Method: {}, Path: {}, Query: {}", method, path, query);

        try {
            filterChain.doFilter(servletRequest, servletResponse);
        } finally {
            long duration = System.currentTimeMillis() - startTime;
            int status = httpServletResponse.getStatus();

            if (status >= 400) {
                logger.warn("Outgoing response - Status: {}, Duration: {}ms", status, duration);
            } else {
                logger.info("Outgoing response - Status: {}, Duration: {}ms", status, duration);
            }
        }
    }
}