package br.com.onebyone.auto4doc.db.repository;

import lombok.*;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.Base64;

@Data
public class EmpresaEstabelecimentoPrestadorFilter {
    private String id;
    private String empresa;
    private String estabelecimento;
    private String prestador;
    private boolean uploadBloqueado;
}
