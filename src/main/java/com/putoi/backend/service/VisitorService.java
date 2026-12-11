package com.putoi.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.putoi.backend.dto.ApiResponse;
import com.putoi.backend.dto.VisitorDto.VisitorCountryResponse;
import com.putoi.backend.models.Visit;
import com.putoi.backend.repository.VisitRepository;
import jakarta.servlet.http.HttpServletRequest;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class VisitorService {

    private final VisitRepository visitRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();

    // Garam hash agar IP tidak bisa ditebak balik dari database
    @Value("${app.visitor.salt:${jwt.secret:putoi}}")
    private String salt;

    // Layanan GeoIP; dipakai bila server tidak di belakang Cloudflare (header CF-IPCountry)
    @Value("${app.visitor.geoip-url:http://ip-api.com/json/%s?fields=status,countryCode}")
    private String geoIpUrl;

    public ApiResponse<String> track(HttpServletRequest request) {
        String ip = clientIp(request);
        if (ip == null || isLocal(ip)) {
            return ok("Skipped");
        }

        String hash = sha256(ip + "|" + LocalDate.now() + "|" + salt);
        if (visitRepository.existsByVisitorHash(hash)) {
            return ok("Already counted");
        }

        String country = countryOf(request, ip);
        if (country == null) {
            return ok("Unknown country");
        }

        try {
            visitRepository.save(Visit.builder().visitorHash(hash).countryCode(country).build());
        } catch (DataIntegrityViolationException e) {
            // dua request bersamaan dari pengunjung yang sama: cukup satu yang tercatat
        }
        return ok("Counted");
    }

    public ApiResponse<List<VisitorCountryResponse>> top(int limit) {
        int size = Math.min(Math.max(limit, 1), 50);
        List<VisitorCountryResponse> data = visitRepository.topCountries(PageRequest.of(0, size)).stream()
                .map(c -> VisitorCountryResponse.builder()
                .countryCode(c.getCountryCode())
                .countryName(countryName(c.getCountryCode()))
                .total(c.getTotal())
                .build())
                .toList();
        return ApiResponse.<List<VisitorCountryResponse>>builder()
                .code("00").message("Success").data(data).build();
    }

    static String countryName(String code) {
        String name = new Locale("", code).getDisplayCountry(Locale.ENGLISH);
        return name.isBlank() ? code : name;
    }

    // shortcut: percaya X-Forwarded-For karena backend di belakang reverse proxy; bila tidak, header ini bisa dipalsukan
    static String clientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    static boolean isLocal(String ip) {
        try {
            InetAddress a = InetAddress.getByName(ip);
            return a.isLoopbackAddress() || a.isSiteLocalAddress() || a.isLinkLocalAddress() || a.isAnyLocalAddress();
        } catch (Exception e) {
            return true;
        }
    }

    private String countryOf(HttpServletRequest request, String ip) {
        String cf = request.getHeader("CF-IPCountry");
        if (validCode(cf)) {
            return cf.toUpperCase();
        }
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(String.format(geoIpUrl, ip)))
                    .timeout(Duration.ofSeconds(3)).GET().build();
            JsonNode body = objectMapper.readTree(http.send(req, HttpResponse.BodyHandlers.ofString()).body());
            String code = body.path("countryCode").asText(null);
            return "success".equals(body.path("status").asText()) && validCode(code) ? code.toUpperCase() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean validCode(String code) {
        return code != null && code.matches("[A-Za-z]{2}") && !"XX".equalsIgnoreCase(code);
    }

    private static String sha256(String s) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static ApiResponse<String> ok(String msg) {
        return ApiResponse.<String>builder().code("00").message(msg).build();
    }
}
