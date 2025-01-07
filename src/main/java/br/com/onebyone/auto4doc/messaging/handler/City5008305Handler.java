package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3159605Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City5008305Dictionary;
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
public class City5008305Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5008305Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5008305Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City5008305Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5008305Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 1));
                nfse.setCancelada("N");
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5008305Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5008305Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5008305Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5008305Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    String dataHoraString = content.get(i + 1).replace("às", "");
                    dataHoraString = dataHoraString.replaceAll("\\s+", " ");
                    nfse.setDhEmissao(LocalDateTime.parse(dataHoraString, dateFormat));
                    indexVisited.add(i + 1);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5008305Dictionary.NUMERO_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5008305Dictionary.NUMERO_RPS)) {
                if (TextSimilarityComparator.findSimilarity(City5008305Dictionary.OPTANTE, normalizeString(content.get(i + 8))) > THRESHOLD_COMPARISON) continue;
                nfse.setRpsNumero(content.get(i + 5));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5008305Dictionary.SERIE_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5008305Dictionary.SERIE_RPS)) {
                if (TextSimilarityComparator.findSimilarity(City5008305Dictionary.OPTANTE, normalizeString(content.get(i + 7))) > THRESHOLD_COMPARISON) continue;
                nfse.setRpsNumero(content.get(i + 5));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5008305Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5008305Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City5008305Dictionary.TOMADOR_SERVICOS, normalizeString(content.get(line))) < THRESHOLD_COMPARISON) {
                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            prestador.setId(cnpj);
                            nfse.setPrestador(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    if (TextSimilarityComparator.findSimilarity(City5008305Dictionary.LOGRADOURO,ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        prestador.setNome(content.get(line - 1));
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5008305Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5008305Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City5008305Dictionary.DESCRICAO_SERVICOS, normalizeString(content.get(line))) < THRESHOLD_COMPARISON) {

                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            estabelecimento.setId(cnpj);
                            nfse.setEstabelecimento(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    if (TextSimilarityComparator.findSimilarity(City5008305Dictionary.LOGRADOURO,ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line - 1));
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City5008305Dictionary.DESCRICAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City5008305Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith(City5008305Dictionary.DESCRICAO_SERVICOS_LIMITE))) {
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

            if (normalizedContent.startsWith(City5008305Dictionary.CODIGO_SERVICO_LC_116)) {
                String codigoServico = getCodigoServico(normalizedContent.split(":")[1]);
                if (codigoServico != null){
                    nfse.setServicoLC116(codigoServico);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5008305Dictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5008305Dictionary.ALIQUOTA_ISS)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5008305Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5008305Dictionary.CODIGO_SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 6));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                }
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5008305Dictionary.VALOR_SERVICO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5008305Dictionary.VALOR_SERVICO_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5008305Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5008305Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5008305Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5008305Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5008305Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5008305Dictionary.ISS_RETIDO)) {
                if (content.get(i + 7).endsWith("Não")) {
                    nfse.setIssRetido("N");
                } else {
                    nfse.setIssRetido("S");
                }
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5008305Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5008305Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5008305Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5008305Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5008305Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5008305Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 6)));
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 6);
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5008305Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5008305Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.startsWith(City5008305Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(normalizedContent.split(": ")[1]));
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.TRES_LAGOAS.getCityCode(),
                        AvailableCities.TRES_LAGOAS.getName(),
                        AvailableCities.TRES_LAGOAS.getUf(),
                        null));
    }
}
