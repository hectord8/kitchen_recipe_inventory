package com.example.kitchen.Jwt;

import com.example.kitchen.customer.Customer;
import com.example.kitchen.customer.CustomerDAO;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {

  private static final Logger log = LoggerFactory.getLogger(AuthController.class);

  @Value("${app.cookie.secure:true}")
  private boolean cookieSecure;

  @Value("${app.cookie.domain:}")
  private String cookieDomain;

  @Value("${app.jwt.expirationMinutes:60}")
  private long expirationMinutes;

  private final CustomerDAO customerDao;
  private final PasswordEncoder passwordEncoder;
  private final JwtService jwtService;

  public AuthController(
      CustomerDAO customerDao, PasswordEncoder passwordEncoder, JwtService jwtService) {
    this.customerDao = customerDao;
    this.passwordEncoder = passwordEncoder;
    this.jwtService = jwtService;
  }

  record LoginRequest(String email, String password) {}

  record LoginResponse(String token, Customer customer) {}

  @PostMapping("/login")
  public ResponseEntity<?> login(@RequestBody LoginRequest req, HttpServletResponse httpRes) {
    try {
      Customer db = customerDao.getCustomerByLogin(req.email());
      if (db == null) return ResponseEntity.status(401).body("Invalid login (no user)");

      boolean ok = passwordEncoder.matches(req.password(), db.getPassword());
      if (!ok) return ResponseEntity.status(401).body("Invalid login (wrong password)");

      String token =
          jwtService.generateToken(db.getEmail(), Map.of("id", db.getId(), "role", db.getRole()));
      db.setPassword(null);

      httpRes.addCookie(tokenCookie(token, (int) (expirationMinutes * 60)));

      return ResponseEntity.ok(new LoginResponse(token, db));
    } catch (Exception e) {
      if (log.isErrorEnabled()) {
        log.error("Login failed for {}", req.email(), e);
      }
      return ResponseEntity.status(500).body("Server error: " + e.getMessage());
    }
  }

  @PostMapping("/logout")
  public ResponseEntity<?> logout(HttpServletResponse httpRes) {
    httpRes.addCookie(tokenCookie(null, 0));
    return ResponseEntity.ok().build();
  }

  /**
   * Browsers reject SameSite=None cookies that aren't Secure, so over plain http (local dev) use
   * Lax instead. localhost:3000 and localhost:8080 count as the same site, so Lax still works.
   */
  private Cookie tokenCookie(String value, int maxAgeSeconds) {
    Cookie cookie = new Cookie("token", value);
    cookie.setHttpOnly(true);
    cookie.setSecure(cookieSecure);
    cookie.setPath("/");
    cookie.setMaxAge(maxAgeSeconds);
    cookie.setAttribute("SameSite", cookieSecure ? "None" : "Lax");
    if (!cookieDomain.isEmpty()) {
      cookie.setDomain(cookieDomain);
    }
    return cookie;
  }

  @GetMapping("/me")
  public ResponseEntity<?> me(org.springframework.security.core.Authentication auth) {
    if (auth == null) return ResponseEntity.status(401).build();

    String email = auth.getName(); // this will now be the email (principal)
    Customer db = customerDao.getCustomerByLogin(email);
    if (db == null) return ResponseEntity.status(401).build();

    db.setPassword(null);
    return ResponseEntity.ok(db);
  }
}
