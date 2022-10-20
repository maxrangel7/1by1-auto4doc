package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.config.security.RefreshTokenService;
import br.com.onebyone.auto4doc.db.entity.RefreshToken;
import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import br.com.onebyone.auto4doc.db.model.*;
import br.com.onebyone.auto4doc.exception.TokenRefreshException;
import io.swagger.annotations.Api;
import lombok.extern.slf4j.Slf4j;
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
import java.util.stream.Collectors;

@Api(value = "API REST Auto4Doc")
@Slf4j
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
        ResponseDTO response = null;
        try {
            Authentication authentication = authenticationManager.authenticate(dadosLogin);
            SecurityContextHolder.getContext().setAuthentication(authentication);
            UsuarioEntity usuario = (UsuarioEntity) authentication.getPrincipal();

            String jwt = jwtUtils.generateJwtToken(authentication);

            List<String> roles = usuario.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                    .collect(Collectors.toList());

            RefreshToken refreshToken = refreshTokenService.createRefreshToken(usuario.getEmail());
            response = ResponseDTO.builder()
                    .level(ResponseLevel.INFO)
                    .content(new JwtResponse(jwt, refreshToken.getToken(), usuario.getId(),
                            usuario.getUsername(), usuario.getEmail(), roles)).build();
            return ResponseEntity.ok(response);
        } catch (AuthenticationException e) {
            log.error(e.getMessage());
            if (e instanceof InternalAuthenticationServiceException) {
                response = ResponseDTO.builder()
                        .level(ResponseLevel.ERROR)
                        .message("Usuário e (ou) senha incorretos")
                        .build();
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
            }
            response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Erro não esperado na autenticação")
                    .build();
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }
    }

    @PostMapping("/refreshToken")
    public ResponseEntity<?> refreshtoken(@Valid @RequestBody TokenRefreshRequest request) {
        String requestRefreshToken = request.getRefreshToken();

        try {
            return refreshTokenService.findByToken(requestRefreshToken)
                    .map(refreshTokenService::verifyExpiration)
                    .map(RefreshToken::getUsuario)
                    .map(user -> {
                        String token = jwtUtils.generateTokenFromEmail(user.getEmail());
                        ResponseDTO response = ResponseDTO.builder()
                                .level(ResponseLevel.INFO)
                                .content(new TokenRefreshResponse(token, requestRefreshToken))
                                .build();
                        return ResponseEntity.ok(response);
                    })
                    .orElseThrow(TokenRefreshException::new);
        } catch (Exception e) {
            ResponseDTO response = ResponseDTO.builder()
                    .level(ResponseLevel.ERROR)
                    .message("Erro ao autenticar usuário, efetuar login novamente")
                    .build();
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }
    }
}
