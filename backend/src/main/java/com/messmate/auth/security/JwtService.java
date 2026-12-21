package com.messmate.auth.security;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
@Service
public class JwtService {
 public static final String COOKIE="messmate_session";
 private final SecretKey key;private final long expirySeconds;
 public JwtService(@Value("${app.jwt.secret}") String secret,@Value("${app.jwt.expiry-seconds:900}") long expirySeconds){byte[] bytes;try{bytes=Base64.getDecoder().decode(secret);}catch(IllegalArgumentException ex){throw new IllegalArgumentException("JWT_SECRET must be base64-encoded",ex);}if(bytes.length<32)throw new IllegalArgumentException("JWT_SECRET must decode to at least 32 bytes");if(expirySeconds<60)throw new IllegalArgumentException("JWT expiry must be at least 60 seconds");this.key=Keys.hmacShaKeyFor(bytes);this.expirySeconds=expirySeconds;}
 public String issue(String subject){Instant now=Instant.now();return Jwts.builder().id(java.util.UUID.randomUUID().toString()).subject(subject).issuedAt(Date.from(now)).expiration(Date.from(now.plusSeconds(expirySeconds))).signWith(key).compact();}
 public String subject(String token){try{return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject();}catch(JwtException|IllegalArgumentException ex){return null;}}
 public Instant expiresAt(String token){try{return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getExpiration().toInstant();}catch(JwtException|IllegalArgumentException|NullPointerException ex){return null;}}
 public long expirySeconds(){return expirySeconds;}
}

