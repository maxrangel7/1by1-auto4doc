package br.com.onebyone.auto4doc.config.security;

import br.com.onebyone.auto4doc.db.model.JwtUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.expression.DefaultWebSecurityExpressionHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.util.Arrays;

@Configuration
@EnableGlobalMethodSecurity(prePostEnabled = true)
public class WebSecurityConfig {
    private final Environment env;
    private final UsuarioDetailsService usuarioDetailsService;
    private final AuthEntryPointJwt unauthorizedHandler;
    private final JwtUtils jwtUtils;

    public WebSecurityConfig(Environment env, UsuarioDetailsService usuarioDetailsService, AuthEntryPointJwt unauthorizedHandler, JwtUtils jwtUtils) {
        this.env = env;
        this.usuarioDetailsService = usuarioDetailsService;
        this.unauthorizedHandler = unauthorizedHandler;
        this.jwtUtils = jwtUtils;
    }

    @Bean
    public AuthTokenFilter authenticationJwtTokenFilter() {
        return new AuthTokenFilter(jwtUtils, usuarioDetailsService);
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();

        authProvider.setUserDetailsService(usuarioDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());

        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.cors().and().csrf().disable()
                .exceptionHandling().authenticationEntryPoint(unauthorizedHandler).and()
                .sessionManagement().sessionCreationPolicy(SessionCreationPolicy.STATELESS);
        http.authenticationProvider(authenticationProvider());
        http.addFilterBefore(authenticationJwtTokenFilter(), UsernamePasswordAuthenticationFilter.class);

        if (Arrays.stream(env.getActiveProfiles()).anyMatch(profile -> profile.equalsIgnoreCase("dev"))) {
            http.authorizeRequests()
                    .antMatchers("/**").permitAll();
        } else {
            http.authorizeRequests()
                    .expressionHandler(customExpressionHandler())
                    .antMatchers("/upload/**").access("hasRole('EXTERNO') and isFullyAuthenticated()")
                    .antMatchers("/nfses/**").access("hasRole('CLIENTE') and isFullyAuthenticated()")
                    .antMatchers("/external-api/**").access("hasRole('CLIENTE') and isFullyAuthenticated()")
                    .antMatchers("/estabelecimentos/**").access("hasRole('CLIENTE') and isFullyAuthenticated()")
                    .antMatchers("/empresas/**").access("hasRole('CLIENTE') and isFullyAuthenticated()")
                    .antMatchers(HttpMethod.POST, "/prestadores/usuarios").permitAll()
                    .antMatchers("/prestadores/**").access("hasRole('CLIENTE') and isFullyAuthenticated()")
                    .antMatchers(HttpMethod.POST, "/usuarios/esqueceu-senha").permitAll()
                    .antMatchers("/usuarios/externo/**").permitAll()
                    .antMatchers("/usuarios/me").authenticated()
                    .antMatchers("/usuarios/altera-senha").authenticated()
                    .antMatchers("/usuarios/**").access("hasRole('CLIENTE') and isFullyAuthenticated()")
                    .antMatchers("/auth/**").permitAll()
                    .antMatchers("/ws", "/ws/**").permitAll()
                    .antMatchers("/auto4doc/api/ws", "/auto4doc/api/ws/**").permitAll()
                    .antMatchers("/actuator/heap").permitAll()
                    .antMatchers("/**.html").permitAll()
                    .antMatchers("/v2/api-docs").permitAll()
                    .antMatchers("/webjars/**").permitAll()
                    .antMatchers("/configuration/**").permitAll()
                    .antMatchers("/swagger-resources/**").permitAll()
                    .antMatchers("/swagger-ui/**").permitAll()
                    .anyRequest().authenticated();
        }
        return http.build();
    }

    private static RoleHierarchyImpl getRoleHierarchy() {
        RoleHierarchyImpl hierarchy = new RoleHierarchyImpl();
        hierarchy.setHierarchy(
                "ROLE_ADMIN > ROLE_SUPORTE \n" +
                        "ROLE_SUPORTE > ROLE_ADMIN_CLIENTE \n" +
                        "ROLE_ADMIN_CLIENTE > ROLE_CLIENTE \n" +
                        "ROLE_CLIENTE > ROLE_EXTERNO"
        );
        return hierarchy;
    }

    public DefaultWebSecurityExpressionHandler customExpressionHandler() {
        DefaultWebSecurityExpressionHandler expressionHandler = new DefaultWebSecurityExpressionHandler();
        expressionHandler.setRoleHierarchy(getRoleHierarchy());
        return expressionHandler;
    }
}
