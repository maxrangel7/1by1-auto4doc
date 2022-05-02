package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.NotaFiscalEntity;
import br.com.onebyone.auto4doc.db.repository.NotasRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NotaService {

    @Autowired
    private NotasRepository notasRepository;

    public List<NotaFiscalEntity> buscaPorTomador(String cnpjTomador){
        List<NotaFiscalEntity> notas = notasRepository.findByTomador(cnpjTomador);
        return notas;
    }
}
