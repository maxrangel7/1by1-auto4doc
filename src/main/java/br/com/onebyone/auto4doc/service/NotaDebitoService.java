package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.entity.NotaDebitoEntity;
import br.com.onebyone.auto4doc.db.entity.NotaDebitoItemEntity;
import br.com.onebyone.auto4doc.db.repository.NotaDebitoItemRepository;
import br.com.onebyone.auto4doc.db.repository.NotaDebitoRepository;
import br.com.onebyone.auto4doc.model.NotaDebitoDTO;
import br.com.onebyone.auto4doc.model.NotaDebitoItemDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class NotaDebitoService {
    private final NotaDebitoRepository notaDebitoRepository;
    private final NotaDebitoItemRepository notaDebitoItemRepository;

    public NotaDebitoService(NotaDebitoRepository notaDebitoRepository, NotaDebitoItemRepository notaDebitoItemRepository) {
        this.notaDebitoRepository = notaDebitoRepository;
        this.notaDebitoItemRepository = notaDebitoItemRepository;
    }

    public Page<NotaDebitoEntity> findByEstabelecimento(String estabelecimento, Pageable pageable) {
        return this.notaDebitoRepository.findByEstabelecimento(estabelecimento, pageable);
    }

    public NotaDebitoEntity createNotaDebito(NotaDebitoDTO notaDebitoDTO) {
        NotaDebitoEntity notaDebito = new NotaDebitoEntity();
        notaDebito.setEstabelecimento(notaDebitoDTO.getEstabelecimento());
        notaDebito.setFornecedor(notaDebitoDTO.getFornecedor());
        notaDebito.setNumero(notaDebitoDTO.getNumero());
        notaDebito.setDhEmissao(notaDebitoDTO.getDhEmissao());
        notaDebito.setValorND(notaDebitoDTO.getValorND());
        notaDebito.setIndRequisitante(notaDebitoDTO.getIndRequisitante());
        notaDebito.setIndAprovador(notaDebitoDTO.getIndAprovador());

        NotaDebitoEntity notaDebitoCriado =  notaDebitoRepository.save(notaDebito);

        int i = 0;
        for (NotaDebitoItemDTO itemDTO : notaDebitoDTO.getItems()) {
            i = i + 1;
            NotaDebitoItemEntity itemEntity = new NotaDebitoItemEntity();
            itemEntity.setNotaDebito_id(notaDebito.getId().toString());
            itemEntity.setItem(i);
            itemEntity.setPo(itemDTO.getPo());
            itemEntity.setDhDespesa(itemDTO.getDhDespesa());
            itemEntity.setDescricao(itemDTO.getDescricao());
            itemEntity.setValorItem(itemDTO.getValorItem());

            notaDebitoItemRepository.save(itemEntity);
        }

        return notaDebitoRepository.findById(notaDebitoCriado.getId()).orElseThrow();
    }
}
