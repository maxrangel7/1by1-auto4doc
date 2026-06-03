package br.com.onebyone.auto4doc.db.repository;

import br.com.onebyone.auto4doc.db.entity.FaturaEntity;

import java.util.List;

public interface FaturaRepositoryQuery {
    List<FaturaEntity> search(FaturaFilter faturaFilter);
}
