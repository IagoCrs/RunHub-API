package com.runhub.config;

import com.runhub.exception.RateLimitExceededException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    private final int maxRequests;
    private final long windowMillis;
    private final Map<String, Janela> contadores = new ConcurrentHashMap<>();

    public RateLimitInterceptor(@Value("${rate-limit.max-requests:5}") int maxRequests,
                                @Value("${rate-limit.window-seconds:60}") long windowSeconds) {
        this.maxRequests = maxRequests;
        this.windowMillis = windowSeconds * 1000;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!"POST".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String cliente = identificarCliente(request);
        long agora = System.currentTimeMillis();
        limparExpirados(agora);

        Janela janela = contadores.compute(cliente, (chave, atual) -> {
            if (atual == null || agora - atual.inicio() >= windowMillis) {
                return new Janela(agora, 1);
            }
            return new Janela(atual.inicio(), atual.total() + 1);
        });

        if (janela.total() > maxRequests) {
            long restante = windowMillis - (agora - janela.inicio());
            long segundos = Math.max(1, (restante + 999) / 1000);
            throw new RateLimitExceededException(
                    "Limite de requisições excedido. Tente novamente em " + segundos + " segundos",
                    segundos);
        }

        return true;
    }

    private String identificarCliente(HttpServletRequest request) {
        String encaminhado = request.getHeader("X-Forwarded-For");
        if (encaminhado != null && !encaminhado.isBlank()) {
            return encaminhado.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private void limparExpirados(long agora) {
        if (contadores.size() > 1000) {
            contadores.entrySet().removeIf(e -> agora - e.getValue().inicio() >= windowMillis);
        }
    }

    private record Janela(long inicio, int total) {
    }
}