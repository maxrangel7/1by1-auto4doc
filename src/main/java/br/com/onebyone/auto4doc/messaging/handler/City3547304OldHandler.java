package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3547304OldDictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3539202Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.DateValidatorUsingDateTimeFormatter;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City3547304OldHandler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547304OldDictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547304OldDictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3547304OldDictionary.RAZAO_SOCIAL_PRESTADOR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547304OldDictionary.RAZAO_SOCIAL_PRESTADOR)) {
                if (TextSimilarityComparator.findSimilarity(City3547304OldDictionary.NOTA_FISCAL_SERVICOS, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) {
                    prestador.setNome(content.get(i + 2));
                } else {
                    prestador.setNome(content.get(i + 1));
                }
                continue;
            }

            if (normalizedContent.startsWith(City3547304OldDictionary.CPF_CNPJ_PRESTADOR) && labelVisited.add(City3547304OldDictionary.CPF_CNPJ_PRESTADOR)) {
                String cnpj = getCnpj(normalizedContent);
                if (cnpj != null){
                    cnpj = cnpj.replaceAll("[^0-9]", "");
                    prestador.setId(cnpj);
                    nfse.setPrestador(cnpj);
                }
                continue;
            }

            if (normalizedContent.startsWith(City3547304OldDictionary.CODIGO_SERVICO) && labelVisited.add(City3547304OldDictionary.CODIGO_SERVICO)) {
                String codigoServico = getCodigoServico(normalizedContent);
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
                continue;
            }

            if (normalizedContent.startsWith(City3547304OldDictionary.NUMERO_NOTA) && labelVisited.add(City3547304OldDictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(normalizedContent.split(" ")[1]);
                nfse.setCancelada("N");
                continue;
            }

            if (normalizedContent.startsWith(City3547304OldDictionary.DATA_HORA_EMISSAO) && labelVisited.add(City3547304OldDictionary.DATA_HORA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDate.parse(normalizedContent.split(":")[1].trim(), dateFormat).atStartOfDay());
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (normalizedContent.startsWith(City3547304OldDictionary.TOMADOR_SERVICOS) && labelVisited.add(City3547304OldDictionary.TOMADOR_SERVICOS)) {
                if (TextSimilarityComparator.findSimilarity(City3547304OldDictionary.ENDERECO, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) {
                    estabelecimento.setNome(normalizedContent.split(" ")[1]);
                } else {
                    estabelecimento.setNome(content.get(i + 1));
                }

                int line = i + 1;
                boolean cnpjExtracted = false;
                while (!(normalizeString(content.get(line)).startsWith(City3547304OldDictionary.TOMADOR_LIMITE))) {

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

            if (TextSimilarityComparator.findSimilarity(City3547304OldDictionary.DESCRICAO_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547304OldDictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                String lineContent = normalizeString(content.get(line));
                while (!(normalizeString(content.get(line)).startsWith(City3547304OldDictionary.DESCRICAO_SERVICOS_LIMITE))) {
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

            if (TextSimilarityComparator.findSimilarity(City3547304OldDictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547304OldDictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 6)));
                if (convertValueToDouble(content.get(i + 6)) > 0) {
                    nfse.setIssRetido("S");
                } else {
                    nfse.setIssRetido("N");
                }
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547304OldDictionary.IRRF, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547304OldDictionary.IRRF)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547304OldDictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547304OldDictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547304OldDictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547304OldDictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547304OldDictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547304OldDictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547304OldDictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547304OldDictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547304OldDictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547304OldDictionary.ALIQUOTA_ISS)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 2)));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547304OldDictionary.VALOR_TOTAL_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547304OldDictionary.VALOR_TOTAL_NOTA)) {
                if (content.get(i + 1).contains("Valor aproximado")) {
                    if (content.get(i + 10).contains("Assinatura Digital")) {
                        nfse.setValorServico(convertValueToDouble(content.get(i + 9)));
                        nfse.setValorNota(convertValueToDouble(content.get(i + 9)));
                        indexVisited.add(i + 9);
                        continue;
                    }
                    nfse.setValorServico(convertValueToDouble(content.get(i + 10)));
                    nfse.setValorNota(convertValueToDouble(content.get(i + 10)));
                    indexVisited.add(i + 10);
                } else {
                    if (content.get(i + 8).contains("Assinatura Digital")) {
                        nfse.setValorServico(convertValueToDouble(content.get(i + 7)));
                        nfse.setValorNota(convertValueToDouble(content.get(i + 7)));
                        indexVisited.add(i + 7);
                        continue;
                    }
                    nfse.setValorServico(convertValueToDouble(content.get(i + 8)));
                    nfse.setValorNota(convertValueToDouble(content.get(i + 8)));
                    indexVisited.add(i + 8);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547304OldDictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547304OldDictionary.CODIGO_VERIFICACAO)) {
                StringBuilder assinaturaDigital = new StringBuilder();
                int numberOfLines = i + 4;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    assinaturaDigital.append(content.get(line));
                    assinaturaDigital.append("\n");
                    indexVisited.add(line);
                }
                nfse.setCodigoVerificacao(assinaturaDigital.toString());
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.SANTANA_DE_PARNAIBA.getCityCode(),
                        AvailableCities.SANTANA_DE_PARNAIBA.getName(),
                        AvailableCities.SANTANA_DE_PARNAIBA.getUf(),
                        null));
    }
}
