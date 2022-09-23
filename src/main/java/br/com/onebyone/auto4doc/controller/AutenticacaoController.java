package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.config.security.RefreshTokenService;
import br.com.onebyone.auto4doc.db.entity.RefreshToken;
import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import br.com.onebyone.auto4doc.db.model.*;
import br.com.onebyone.auto4doc.exception.TokenRefreshException;
import io.swagger.annotations.Api;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Api(value = "API REST Auto4Doc")
@RestController
@CrossOrigin(origins = "*")
@RequestMapping(value = "/auth")
public class AutenticacaoController {
    private final AuthenticationManager authenticationManager;
    private final RefreshTokenService refreshTokenService;
    private final JwtUtils jwtUtils;

    public AutenticacaoController(AuthenticationManager authenticationManager, RefreshTokenService refreshTokenService, JwtUtils jwtUtils) {
        this.authenticationManager = authenticationManager;
        this.refreshTokenService = refreshTokenService;
        this.jwtUtils = jwtUtils;
    }

    @PostMapping("/token")
    public ResponseEntity<?> autenticar(@RequestBody Login form) {
        UsernamePasswordAuthenticationToken dadosLogin = form.converter();
        try {
            Authentication authentication = authenticationManager.authenticate(dadosLogin);
            SecurityContextHolder.getContext().setAuthentication(authentication);
            UsuarioEntity usuario = (UsuarioEntity) authentication.getPrincipal();

            String jwt = jwtUtils.generateJwtToken(authentication);

            List<String> roles = usuario.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                    .collect(Collectors.toList());

            RefreshToken refreshToken = refreshTokenService.createRefreshToken(usuario.getEmail());

            return ResponseEntity.ok(new JwtResponse(jwt, refreshToken.getToken(), usuario.getId(),
                    usuario.getUsername(), usuario.getEmail(), roles));
        } catch (AuthenticationException e) {
            Map<String, String> error = Map.of("ErrorMessage", e.getMessage());
            HttpStatus httpStatus = HttpStatus.UNAUTHORIZED;
            if (e instanceof InternalAuthenticationServiceException) {
                httpStatus = HttpStatus.INTERNAL_SERVER_ERROR;
            }
            return ResponseEntity.status(httpStatus).body(error);
        }
    }

    @PostMapping("/refreshToken")
    public ResponseEntity<?> refreshtoken(@Valid @RequestBody TokenRefreshRequest request) {
        String requestRefreshToken = request.getRefreshToken();

        return refreshTokenService.findByToken(requestRefreshToken)
                .map(refreshTokenService::verifyExpiration)
                .map(RefreshToken::getUsuario)
                .map(user -> {
                    String token = jwtUtils.generateTokenFromEmail(user.getEmail());
                    return ResponseEntity.ok(new TokenRefreshResponse(token, requestRefreshToken));
                })
                .orElseThrow(() -> new TokenRefreshException(requestRefreshToken,
                        "Refresh token is not in database!"));
    }
}
