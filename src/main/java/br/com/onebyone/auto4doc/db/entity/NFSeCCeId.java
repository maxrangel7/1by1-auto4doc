package br.com.onebyone.auto4doc.db.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.Objects;

@Getter
@Setter
@RequiredArgsConstructor
public class NFSeCCeId implements Serializable {
    private Long nfseId;

    private Integer sequencia;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NFSeCCeId nfSeCCeId = (NFSeCCeId) o;
        return Objects.equals(nfseId, nfSeCCeId.nfseId) && Objects.equals(sequencia, nfSeCCeId.sequencia);
    }

    @Override
    public int hashCode() {
        return Objects.hash(nfseId, sequencia);
    }
}