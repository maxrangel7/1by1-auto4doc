package br.com.onebyone.auto4doc.db.repository;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Data
public class UsuarioPorEmpresaFilter {
    private String id;
    private String email;
    private String nome;
    private String perfil;
    private String empresa;
}
