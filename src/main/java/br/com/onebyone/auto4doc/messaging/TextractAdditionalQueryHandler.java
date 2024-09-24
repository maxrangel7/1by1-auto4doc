package br.com.onebyone.auto4doc.messaging;

import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.service.NFSeService;

public class TextractAdditionalQueryHandler {
    private final NFSeService nfSeService;

    public TextractAdditionalQueryHandler(NFSeService nfSeService) {
        this.nfSeService = nfSeService;
    }

    public void handleResultQuery(String nfseId, String content) {
        // TODO
        NFSeEntity nfSeEntity = nfSeService.findById(Long.valueOf(nfseId));
        nfSeEntity.setValorIrrf(0);
        nfSeEntity.setValorCofins(0);
        nfSeEntity.setValorInss(0);
        nfSeEntity.setValorPis(0);
        nfSeEntity.setValorCsll(0);
        nfSeService.saveNFSe(nfSeEntity);
    }
}
