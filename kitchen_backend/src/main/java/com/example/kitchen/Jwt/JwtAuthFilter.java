package com.example.kitchen.Jwt;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

  private static final String HTTP_METHOD_OPTIONS = "OPTIONS";
  private static final String TOKEN_COOKIE = "token";
  private static final String BEARER_PREFIX = "Bearer ";

  private final JwtService jwtService;

  public JwtAuthFilter(JwtService jwtService) {
    this.jwtService = jwtService;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {

    // Let preflight through
    if (HTTP_METHOD_OPTIONS.equalsIgnoreCase(request.getMethod())) {
      chain.doFilter(request, response);
      return;
    }

    String token = extractToken(request);
    if (token == null) {
      chain.doFilter(request, response);
      return;
    }

    // Only set auth if not already authenticated
    if (SecurityContextHolder.getContext().getAuthentication() == null
        && jwtService.isValid(token)) {
      String email = jwtService.extractSubject(token); // subject = email

      var authToken =
          new UsernamePasswordAuthenticationToken(
              email, // principal (who)
              null,
              List.of() // authorities (none for now)
              );

      authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
      SecurityContextHolder.getContext().setAuthentication(authToken);
    }

    chain.doFilter(request, response);
  }

  private static String extractToken(HttpServletRequest request) {
    String auth = request.getHeader("Authorization");
    if (auth != null && auth.startsWith(BEARER_PREFIX)) {
      return auth.substring(BEARER_PREFIX.length());
    }

    Cookie[] cookies = request.getCookies();
    if (cookies != null) {
      for (Cookie c : cookies) {
        if (TOKEN_COOKIE.equals(c.getName())) {
          String value = c.getValue();
          if (value != null && !value.isEmpty()) {
            return value;
          }
        }
      }
    }

    return null;
  }
}
