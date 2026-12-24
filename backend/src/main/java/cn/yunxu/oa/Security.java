package cn.yunxu.oa;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.server.ResponseStatusException;
import javax.crypto.SecretKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;

@RestController
@RequestMapping("/api")
class Security {
    final JdbcTemplate db;
    final StringRedisTemplate redis;
    final SecretKey key;
    final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    final boolean demo;
    static final Duration TTL = Duration.ofHours(8);

    Security(JdbcTemplate db, StringRedisTemplate redis, @Value("${oa.secret}") String secret, @Value("${oa.demo}") boolean demo) {
        this.db = db;
        this.redis = redis;
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.demo = demo;
    }

    private User user(long id) {
        return db.query("""
                SELECT e.*,d.name department,r.code,r.name role_name
                FROM employee e JOIN department d ON d.id=e.dept_id
                JOIN employee_role er ON e.id=er.user_id JOIN oa_role r ON r.code=er.role_code
                WHERE e.active=1 AND e.id=?
                """, (rs, i) -> new User(id,rs.getString("name"),rs.getLong("dept_id"),rs.getString("department"),
                rs.getString("job"),rs.getString("code"),rs.getString("role_name"),rs.getInt("version"),
                db.queryForList("SELECT permission_code FROM role_permission WHERE role_code=?",String.class,rs.getString("code"))),
                id).stream().findFirst().orElse(null);
    }

    @Bean
    SecurityFilterChain chain(HttpSecurity http) throws Exception {
        return http.csrf(c -> c.disable()).sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a.requestMatchers("/api/login","/api/config","/error").permitAll()
                .requestMatchers("/api/**").authenticated().anyRequest().permitAll())
            .exceptionHandling(e -> e.authenticationEntryPoint((req,res,err) -> error(res,401,"请重新登录")))
            .addFilterBefore(new OncePerRequestFilter() {
                @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)
                        throws IOException, ServletException {
                    String bearer = req.getHeader("Authorization");
                    if (bearer != null && bearer.startsWith("Bearer ")) {
                        try {
                            Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(bearer.substring(7)).getPayload();
                            User u = user(Long.parseLong(claims.getSubject()));
                            if (u != null && Objects.equals(u.version(),claims.get("ver")) &&
                                    !Boolean.TRUE.equals(redis.hasKey("yunxu:logout:"+claims.getId()))) {
                                req.setAttribute("tokenId",claims.getId());
                                SecurityContextHolder.getContext().setAuthentication(
                                    new UsernamePasswordAuthenticationToken(u,null,u.permissions().stream().map(SimpleGrantedAuthority::new).toList()));
                            }
                        } catch (JwtException | IllegalArgumentException ex) {
                            error(res,401,"登录已失效"); return;
                        } catch (DataAccessException ex) {
                            error(res,503,"认证服务暂不可用"); return;
                        }
                    }
                    chain.doFilter(req,res);
                }
            }, UsernamePasswordAuthenticationFilter.class).build();
    }

    private static void error(HttpServletResponse res,int status,String message) throws IOException {
        res.setStatus(status);
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write("{\"message\":\""+message+"\"}");
    }

    record Login(String username,String password) {}
    @GetMapping("/config") Map<String,Boolean> config() { return Map.of("demo",demo); }
    @PostMapping("/login") Map<String,Object> login(@RequestBody Login input) {
        String username = Check.text(input.username(),32,"账号");
        String limit = "yunxu:attempt:"+username.toLowerCase(Locale.ROOT);
        Long attempts = redis.opsForValue().increment(limit);
        if (Objects.equals(attempts,1L)) redis.expire(limit,Duration.ofMinutes(5));
        if (attempts != null && attempts>10) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"请在 5 分钟后重试");
        var row = db.queryForList("SELECT id,password_hash FROM employee WHERE username=? AND active=1", username);
        if (row.isEmpty() || input.password()==null || !encoder.matches(input.password(),row.get(0).get("password_hash").toString()))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"账号或密码有误，或账号已停用");
        redis.delete(limit);
        User u = user(((Number)row.get(0).get("id")).longValue());
        String token = Jwts.builder().id(UUID.randomUUID().toString()).subject(String.valueOf(u.id()))
                .claim("ver",u.version()).issuedAt(new Date()).expiration(new Date(System.currentTimeMillis()+TTL.toMillis()))
                .signWith(key).compact();
        return Map.of("token",token,"user",u);
    }
    @GetMapping("/me") User me(@AuthenticationPrincipal User u) { return u; }
    @PostMapping("/logout") void logout(@RequestAttribute String tokenId) {
        redis.opsForValue().set("yunxu:logout:"+tokenId,"1",TTL);
    }
}

@RestControllerAdvice
class Errors {
    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<?> status(ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("message",e.getReason()));
    }
    @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
    ResponseEntity<?> conflict() {
        return ResponseEntity.status(409).body(Map.of("message","数据重复或仍有关联记录，请检查后重试"));
    }
    @ExceptionHandler(org.springframework.http.converter.HttpMessageNotReadableException.class)
    ResponseEntity<?> invalid() {
        return ResponseEntity.badRequest().body(Map.of("message","请检查日期、金额和表单格式"));
    }
}
