package edu.kit.quak.infrastructure.imports.in.web.rest;

import edu.kit.quak.infrastructure.imports.exceptions.ImportRateLimitExceededException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.lang.NonNull;
import org.springframework.web.servlet.HandlerInterceptor;

/** Rejects clients that create too many imports before the request body is read. */
@RequiredArgsConstructor
public class ImportRateLimitInterceptor implements HandlerInterceptor {

    private final ImportRateLimiter rateLimiter;

    @Override
    public boolean preHandle(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull Object handler) {
        if (HttpMethod.POST.matches(request.getMethod()) && !rateLimiter.tryAcquire(request.getRemoteAddr())) {
            throw new ImportRateLimitExceededException(ImportRateLimiter.WINDOW);
        }
        return true;
    }
}
