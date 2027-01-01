package com.levelup.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class ServiceAssertionFilter extends OncePerRequestFilter {
    private static final String ASSERTION_HEADER = "X-Service-Assertion";
    private final ObjectProvider<ServiceAssertionVerifier> verifierProvider;
    private final boolean required;
    private final int maximumBodyBytes;

    @Autowired
    public ServiceAssertionFilter(
            ObjectProvider<ServiceAssertionVerifier> verifierProvider,
            @Value("${service.assertion.required:false}") boolean required,
            @Value("${service.assertion.maximum-body-bytes:10485760}") int maximumBodyBytes) {
        this.verifierProvider = verifierProvider;
        this.required = required;
        this.maximumBodyBytes = maximumBodyBytes;
        if (maximumBodyBytes < 1) throw new IllegalArgumentException("Maximum request body size must be positive");
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Enumeration<String> values = request.getHeaders(ASSERTION_HEADER);
        if (values == null || !values.hasMoreElements()) {
            if (required) {
                writeError(response, 401, "SERVICE_ASSERTION_REQUIRED");
                return;
            }
            chain.doFilter(request, response);
            return;
        }
        String token = values.nextElement();
        if (values.hasMoreElements() || token == null || token.isBlank() || token.contains(",")) {
            writeError(response, 401, "SERVICE_ASSERTION_INVALID");
            return;
        }

        byte[] body = request.getInputStream().readNBytes(maximumBodyBytes + 1);
        if (body.length > maximumBodyBytes) {
            writeError(response, 413, "REQUEST_TOO_LARGE");
            return;
        }
        HttpServletRequest replayableRequest = new CachedBodyRequest(request, body);
        ServiceAssertionVerifier verifier = verifierProvider.getIfAvailable();
        if (verifier == null) {
            writeError(response, 503, "SERVICE_ASSERTION_UNAVAILABLE");
            return;
        }
        try {
            if (!verifier.verify(token, request, body)) {
                writeError(response, 401, "SERVICE_ASSERTION_INVALID");
                return;
            }
        } catch (ReplayProtectionUnavailableException exception) {
            writeError(response, 503, "SERVICE_ASSERTION_UNAVAILABLE");
            return;
        }
        chain.doFilter(replayableRequest, response);
    }

    private static void writeError(HttpServletResponse response, int status, String code) throws IOException {
        byte[] body = ("{\"code\":\"" + code + "\",\"requestId\":\""
                + UUID.randomUUID() + "\"}").getBytes(StandardCharsets.UTF_8);
        response.setStatus(status);
        response.setContentType("application/json");
        response.setContentLength(body.length);
        response.getOutputStream().write(body);
    }

    private static final class CachedBodyRequest extends HttpServletRequestWrapper {
        private final byte[] body;

        private CachedBodyRequest(HttpServletRequest request, byte[] body) {
            super(request);
            this.body = body;
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream input = new ByteArrayInputStream(body);
            return new ServletInputStream() {
                @Override public int read() { return input.read(); }
                @Override public boolean isFinished() { return input.available() == 0; }
                @Override public boolean isReady() { return true; }
                @Override public void setReadListener(ReadListener listener) {
                    throw new UnsupportedOperationException("Asynchronous request reads are not supported");
                }
            };
        }

        @Override public BufferedReader getReader() throws IOException {
            String encoding = getCharacterEncoding();
            return new BufferedReader(new InputStreamReader(
                    getInputStream(), encoding == null ? StandardCharsets.UTF_8 : Charset.forName(encoding)));
        }
        @Override public int getContentLength() { return body.length; }
        @Override public long getContentLengthLong() { return body.length; }
    }
}
