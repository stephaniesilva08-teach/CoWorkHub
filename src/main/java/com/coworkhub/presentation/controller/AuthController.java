package com.coworkhub.presentation.controller;

import com.coworkhub.business.dto.LoginRequest;
import com.coworkhub.business.dto.LoginResponse;
import com.coworkhub.business.dto.UserProfileResponse;
import com.coworkhub.business.service.AuthService;
import com.coworkhub.presentation.docs.ApiOkResponse;
import com.coworkhub.presentation.docs.ApiStandardErrors;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@Tag(name = "Autenticacion", description = "Login con usuario y contrasena, y datos del token")
@ApiStandardErrors
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    @ApiOkResponse
    @Operation(summary = "Iniciar sesion", description = "Valida las credenciales y devuelve un JWT que vence en 60 minutos")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @GetMapping("/perfil")
    @ApiOkResponse
    @Operation(summary = "Consultar perfil", description = "Devuelve usuario, rol y miembroId del token actual")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<UserProfileResponse> profile(Authentication authentication) {
        return ResponseEntity.ok(authService.getProfile(authentication));
    }
}
