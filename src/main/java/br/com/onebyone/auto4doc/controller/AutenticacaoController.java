package br.com.onebyone.auto4doc.controller;

import br.com.onebyone.auto4doc.config.security.TokenService;
import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import br.com.onebyone.auto4doc.db.model.Login;
import br.com.onebyone.auto4doc.db.model.Token;
import io.swagger.annotations.Api;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Api(value = "API REST Auto4Doc")
@RestController
@CrossOrigin(origins = "*")
@RequestMapping(value = "/auth")
public class AutenticacaoController {
    private final AuthenticationManager authManager;
    private final TokenService tokenService;

    public AutenticacaoController(AuthenticationManager authManager, TokenService tokenService) {
        this.authManager = authManager;
        this.tokenService = tokenService;
    }

    @PostMapping("/token")
    public ResponseEntity<Map> autenticar(@RequestBody Login form){
        UsernamePasswordAuthenticationToken dadosLogin = form.converter();
        try {
            Authentication authentication = authManager.authenticate(dadosLogin);
            String permissao = tokenService.getPermissoes(authentication);
            String token = tokenService.gerarToken(authentication);
            String userId = ((UsuarioEntity) authentication.getPrincipal()).getId().toString();

            Map<String, Object> map = new HashMap<>();
            map.put("usuario", userId);
            map.put("permissao", permissao);
            map.put("credencial", new Token(token, "Bearer"));

            return ResponseEntity.ok(map);
        }catch(AuthenticationException e){
            Map<String, String> error = Map.of("ErrorMessage", e.getMessage());
            HttpStatus httpStatus = HttpStatus.UNAUTHORIZED;
            if (e instanceof InternalAuthenticationServiceException) {
                httpStatus = HttpStatus.INTERNAL_SERVER_ERROR;
            }
            return ResponseEntity.status(httpStatus).body(error);
        }
    }
}
