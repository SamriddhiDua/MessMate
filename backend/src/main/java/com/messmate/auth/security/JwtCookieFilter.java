package com.messmate.auth.security;
import com.messmate.auth.repository.UserRepository;
import com.messmate.auth.service.TokenRevocationService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
@Component
public class JwtCookieFilter extends OncePerRequestFilter {
 private final JwtService jwt; private final UserRepository users; private final TokenRevocationService revocations;
 public JwtCookieFilter(JwtService jwt,UserRepository users,TokenRevocationService revocations){this.jwt=jwt;this.users=users;this.revocations=revocations;}
 @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws ServletException,IOException{
  String token=null;Cookie[] cookies=req.getCookies();if(cookies!=null)for(Cookie c:cookies)if(JwtService.COOKIE.equals(c.getName()))token=c.getValue();
  if(token!=null){String email=jwt.subject(token);if(email!=null&&!revocations.isRevoked(token))users.findByEmail(email).filter(u->u.getStatus()==com.messmate.auth.entity.User.Status.ACTIVE).ifPresent(u->SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(u.getEmail(),null,java.util.List.of(new SimpleGrantedAuthority("ROLE_"+u.getRole().name())))));}
  chain.doFilter(req,res);
 }
}
