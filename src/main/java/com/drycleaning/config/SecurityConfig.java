package com.drycleaning.config;
import com.drycleaning.repository.UserRepository;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
@Configuration
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder();}
    @Bean UserDetailsService users(UserRepository repository){
        return name -> repository.findByUsernameIgnoreCase(name)
          .map(u->User.withUsername(u.getUsername()).password(u.getPasswordHash()).roles(u.getRole().name()).build())
          .orElseThrow(()->new UsernameNotFoundException("Пользователь не найден"));
    }
    @Bean SecurityFilterChain security(HttpSecurity http, UserRepository repository) throws Exception {
        return http.addFilterBefore(new org.springframework.web.filter.OncePerRequestFilter(){
            @Override protected void doFilterInternal(jakarta.servlet.http.HttpServletRequest request,jakarta.servlet.http.HttpServletResponse response,jakarta.servlet.FilterChain chain) throws jakarta.servlet.ServletException,java.io.IOException {
                var context=org.springframework.security.core.context.SecurityContextHolder.getContext();
                var auth=context.getAuthentication();
                if(auth!=null && auth.isAuthenticated() && !(auth instanceof org.springframework.security.authentication.AnonymousAuthenticationToken)){
                    var user=repository.findByUsernameIgnoreCase(auth.getName());
                    if(user.isEmpty()){context.setAuthentication(null);}else{var current=user.get();context.setAuthentication(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(current.getUsername(),null,java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_"+current.getRole().name()))));}
                }
                chain.doFilter(request,response);
            }
        },org.springframework.security.web.access.intercept.AuthorizationFilter.class).authorizeHttpRequests(a->a
          .requestMatchers("/login","/register","/css/**","/error").permitAll()
          .requestMatchers("/admin/**").hasRole("ADMIN")
          .requestMatchers("/staff/**").hasAnyRole("MANAGER","ADMIN")
          .anyRequest().authenticated())
          .formLogin(f->f.loginPage("/login").defaultSuccessUrl("/",true).permitAll())
          .logout(l->l.logoutSuccessUrl("/login?logout"))
          .exceptionHandling(e->e.accessDeniedPage("/denied"))
          .build();
    }
}
