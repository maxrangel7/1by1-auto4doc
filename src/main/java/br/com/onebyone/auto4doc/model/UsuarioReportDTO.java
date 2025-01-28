package br.com.onebyone.auto4doc.model;

import br.com.onebyone.auto4doc.model.transformation.DestinationModel;
import br.com.onebyone.auto4doc.util.SheetColumnName;
import br.com.onebyone.auto4doc.util.SheetName;
import lombok.*;
import lombok.extern.slf4j.Slf4j;

import java.util.Date;

@Slf4j
@Getter
@Setter
@ToString
@Builder
@SheetName(name = "Usuários")
public class UsuarioReportDTO  implements DestinationModel {
    @SheetColumnName(name = "ID")
    private Integer id;

    @SheetColumnName(name = "Nome")
    private String nome;

    @SheetColumnName(name = "E-mail")
    private String email;

    @SheetColumnName(name = "Ativo?")
    private String ativo;

    @SheetColumnName(name = "Notificação por email?")
    private String notifica;

    @SheetColumnName(name = "Perfil")
    private String perfil;

    @SheetColumnName(name = "Removido?")
    private String deletado;

    @SheetColumnName(name = "Estabelecimentos associados")
    private String estabelecimentos;

    @SheetColumnName(name = "Criado por")
    private String createdBy;

    @SheetColumnName(name = "Criado em", datePattern = "yyyy-MM-dd hh:mm:ss")
    private Date createdDate;

    @SheetColumnName(name = "Modificador por")
    private String modifiedBy;

    @SheetColumnName(name = "Modificado em", datePattern = "yyyy-MM-dd hh:mm:ss")
    private Date modifiedDate;
}
