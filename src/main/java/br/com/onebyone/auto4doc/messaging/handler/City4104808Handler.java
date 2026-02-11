package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3507506Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City4104808Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City4105805Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City4104808Handler implements CityHandler {
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        String nomePrestador = content.get(0);
        if (normalizeString(nomePrestador).startsWith(City4104808Dictionary.NUMERO_NOTA)) {
            prestador.setNome(content.get(1));
        } else {
            prestador.setNome(content.get(0));
        }

        nfse.setCancelada("N");
        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4104808Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4104808Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City4104808Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4104808Dictionary.NUMERO_NOTA)) {
                if (content.get(i + 2).matches(".*[A-Z].*")) {
                    nfse.setNumeroNota(content.get(i + 3));
                    nfse.setSerie("NFS-e");
                    indexVisited.add(i + 3);
                    continue;
                }
                nfse.setNumeroNota(content.get(i + 2));
                nfse.setSerie("NFS-e");
                indexVisited.add(i + 2);
                continue;
            }

            if (normalizedContent.startsWith(City4104808Dictionary.CPF_CNPJ_PRESTADOR)) {
                String cnpj = getCnpj(normalizedContent);
                if (cnpj != null){
                    cnpj = cnpj.replaceAll("[^0-9]", "");
                    prestador.setId(cnpj);
                    nfse.setPrestador(cnpj);
                }
                continue;
            }

            if (normalizedContent.startsWith(City4104808Dictionary.RPS)) {
                nfse.setRpsNumero(normalizedContent.split(":")[1].replaceAll("[^0-9]", ""));
                continue;
            }

            if (normalizedContent.startsWith(City4104808Dictionary.RPS_SERIE)) {
                nfse.setRpsSerie(normalizedContent.split(":")[1].replaceAll("^\\s+", ""));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4104808Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4104808Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 2), dateFormat));
                    indexVisited.add(i + 2);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4104808Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4104808Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4104808Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4104808Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City4104808Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {

                    if (TextSimilarityComparator.findSimilarity(City4104808Dictionary.RAZAO_SOCIAL, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line + 2));
                    }

                    // Usa regexpara identificar o CNPJ
                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            estabelecimento.setId(cnpj);
                            nfse.setEstabelecimento(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    indexVisited.add(line);

                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City4104808Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City4104808Dictionary.DISCRIMINACAO_SERVICOS)) {
                indexVisited.add(i);

                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith(City4104808Dictionary.VALOR_NOTA))) {
                    // Get ordem compra
                    OrdemCompra ordemCompra = getOrdemCompra(content.get(line));
                    if (ordemCompra != null){
                        nfse.setOrdemServico(ordemCompra.getNumero());
                        nfse.setOrdemServicoLinha(ordemCompra.getLinha());
                    }

                    discriminacao.append(content.get(line));
                    discriminacao.append("\n");
                    indexVisited.add(line);
                    line++;
                }
                nfse.setDescricao(discriminacao.toString());
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4104808Dictionary.VALOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4104808Dictionary.VALOR_SERVICO)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4104808Dictionary.VALOR_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4104808Dictionary.VALOR_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4104808Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4104808Dictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 8),0));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4104808Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4104808Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
            }

            if (TextSimilarityComparator.findSimilarity(City4104808Dictionary.SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4104808Dictionary.SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 8));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                }
                continue;
            }

            if (normalizedContent.contains(City4104808Dictionary.SERVICO_LC116)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                if (codigoServico != null){
                    nfse.setServicoLC116(codigoServico);
                }
                continue;
            }


            if (TextSimilarityComparator.findSimilarity(City4104808Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4104808Dictionary.ISS_RETIDO)) {
                double issRetido = convertValueToDouble(content.get(i + 5));
                if (issRetido > 0) {
                    nfse.setIssRetido("S");
                } else {
                    nfse.setIssRetido("N");
                }
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4104808Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4104808Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4104808Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4104808Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4104808Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4104808Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4104808Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4104808Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4104808Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4104808Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }
        }
        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.CASCAVEL.getCityCode(),
                        AvailableCities.CASCAVEL.getName(),
                        AvailableCities.CASCAVEL.getUf(),
                        null));
    }
}
