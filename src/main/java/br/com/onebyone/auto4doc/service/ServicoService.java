package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.MunicipioServicoLC116Entity;
import br.com.onebyone.auto4doc.db.model.MunicipioServicoId;
import br.com.onebyone.auto4doc.db.repository.MunicipioServicoLC116Repository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Slf4j
@Service
public class ServicoService {
    private final MunicipioServicoLC116Repository municipioServicoLC116Repository;

    public ServicoService(MunicipioServicoLC116Repository municipioServicoLC116Repository) {
        this.municipioServicoLC116Repository = municipioServicoLC116Repository;
    }

    public String getCodigoServicoLC116(String codigoMunicipio, String codigoServico) {
        MunicipioServicoId id = new MunicipioServicoId(codigoMunicipio,codigoServico);

        Optional<MunicipioServicoLC116Entity> optionalMunicipioServicoLC116 =
                municipioServicoLC116Repository.findById(id);

        String codigoServicoLC116 = null;
        if (optionalMunicipioServicoLC116.isPresent()) {
            codigoServicoLC116 = optionalMunicipioServicoLC116.get().getServicoLC116Codigo();
        }
        return codigoServicoLC116;
    }
}
