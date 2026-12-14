package mx.edu.tecdesoftware.market_backend_2026_3_a.config;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseToken;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Valida el header "Authorization: Bearer <token>" de Firebase en todas las rutas /api/**.
 * Si el token es valido, guarda el email del usuario en el request ("userEmail").
 */
@Component
public class FirebaseAuthFilter extends OncePerRequestFilter {

    @Value("${firebase.auth.enabled:true}")
    private boolean authEnabled;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        // Solo protegemos /api/** y dejamos pasar los preflight de CORS
        return !request.getRequestURI().startsWith("/api/")
                || "OPTIONS".equalsIgnoreCase(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        if (!authEnabled) {
            chain.doFilter(request, response);
            return;
        }

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            unauthorized(response, "Falta el header Authorization: Bearer <token>");
            return;
        }

        try {
            String idToken = header.substring(7);
            FirebaseToken token = FirebaseAuth.getInstance().verifyIdToken(idToken);
            request.setAttribute("userEmail", token.getEmail());
            chain.doFilter(request, response);
        } catch (Exception e) {
            unauthorized(response, "Token invalido o expirado");
        }
    }

    private void unauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.getWriter().write("{\"error\":\"" + message + "\"}");
    }
}
