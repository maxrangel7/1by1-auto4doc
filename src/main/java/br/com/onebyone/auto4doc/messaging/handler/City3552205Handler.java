package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3159605Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3552205Dictionary;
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
public class City3552205Handler implements CityHandler{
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

            if (TextSimilarityComparator.findSimilarity(City3552205Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3552205Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (normalizedContent.startsWith(City3552205Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    if (TextSimilarityComparator.findSimilarity(City3552205Dictionary.CODIGO_VERIFICACAO, normalizeString(content.get(i + 3))) > THRESHOLD_COMPARISON) {
                        nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 4), dateFormat));
                        indexVisited.add(i + 4);
                        continue;
                    }
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 6), dateFormat));
                    indexVisited.add(i + 6);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3552205Dictionary.NUMERO_SERIE_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3552205Dictionary.NUMERO_SERIE_NOTA)) {
                if (TextSimilarityComparator.findSimilarity(City3552205Dictionary.CODIGO_VERIFICACAO, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) {
                    String numeroSerieNota = content.get(i + 4);
                    nfse.setNumeroNota(numeroSerieNota.replaceAll("[^0-9]", ""));
                    nfse.setSerie(numeroSerieNota.replaceAll("[^A-Z]", ""));
                    nfse.setCancelada("N");
                    indexVisited.add(i + 4);
                    continue;
                }
                if (content.get(i + 6).contains("/")) {
                    String numeroSerie = content.get(i + 6);
                    nfse.setNumeroNota(numeroSerie.split("/")[0].trim());
                    nfse.setSerie(numeroSerie.split("/")[1].trim());
                    nfse.setCancelada("N");
                    indexVisited.add(i + 6);
                    continue;
                }
                String[] numeroSerieNota = content.get(i + 6).split(" ");
                if (numeroSerieNota.length > 2) {
                    nfse.setNumeroNota(numeroSerieNota[0].trim());
                    nfse.setSerie(numeroSerieNota[2].trim());
                } else {
                    nfse.setNumeroNota(numeroSerieNota[0].trim());
                    nfse.setSerie(numeroSerieNota[1].trim());
                }
                nfse.setCancelada("N");
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3552205Dictionary.NUMERO_SERIE_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3552205Dictionary.NUMERO_SERIE_RPS)) {
                if (content.get(i + 6).contains("/")) {
                    String numeroSerieRPS = content.get(i + 6);
                    nfse.setRpsNumero(numeroSerieRPS.split("/")[0].trim());
                    nfse.setRpsSerie(numeroSerieRPS.split("/")[1].trim());
                    indexVisited.add(i + 6);
                    continue;
                }
                String numeroSerieRPS = content.get(i + 6);
                nfse.setRpsNumero(numeroSerieRPS.split(" ")[0].trim());
                nfse.setRpsSerie(numeroSerieRPS.split(" ")[1].trim());
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3552205Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3552205Dictionary.CODIGO_VERIFICACAO)) {
                if (TextSimilarityComparator.findSimilarity(City3552205Dictionary.NUMERO_SERIE_NOTA, normalizeString(content.get(i - 1))) > THRESHOLD_COMPARISON) {
                    nfse.setCodigoVerificacao(content.get(i + 4));
                    indexVisited.add(i + 4);
                    continue;
                }
                nfse.setCodigoVerificacao(content.get(i + 6));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3552205Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3552205Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3552205Dictionary.TOMADOR_SERVICOS, normalizeString(content.get(line))) < THRESHOLD_COMPARISON) {
                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            prestador.setId(cnpj);
                            nfse.setPrestador(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    if (TextSimilarityComparator.findSimilarity(City3552205Dictionary.RAZAO_SOCIAL, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        prestador.setNome(content.get(line + 1));
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3552205Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3552205Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3552205Dictionary.DESCRICAO_SERVICOS, normalizeString(content.get(line))) < THRESHOLD_COMPARISON) {

                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            estabelecimento.setId(cnpj);
                            nfse.setEstabelecimento(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    if (TextSimilarityComparator.findSimilarity(City3552205Dictionary.RAZAO_SOCIAL, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line + 2));
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3552205Dictionary.DESCRICAO_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3552205Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).contains(City3552205Dictionary.DETALHAMENTO))) {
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

            if (normalizedContent.startsWith(City3552205Dictionary.CODIGO_SERVICO_LC116)) {
                String codigoServico = getCodigoServico(normalizedContent);
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                } else {
                    nfse.setServico(getCodigoServico(content.get(i + 1)));
                    nfse.setServicoLC116(getCodigoServico(content.get(i + 1)));
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3552205Dictionary.VALOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3552205Dictionary.VALOR_SERVICO)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3552205Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3552205Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.startsWith(City3552205Dictionary.ALIQUOTA_ISS) && labelVisited.add(City3552205Dictionary.ALIQUOTA_ISS)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 6), 5)/ 10);
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.startsWith(City3552205Dictionary.VALOR_ISS) && labelVisited.add(City3552205Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3552205Dictionary.IRRF, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3552205Dictionary.IRRF)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3552205Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3552205Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3552205Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3552205Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3552205Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3552205Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3552205Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3552205Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3552205Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3552205Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3552205Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3552205Dictionary.ISS_RETIDO)) {
                double valorIssqn = convertValueToDouble(content.get(i + 7));
                nfse.setIssRetido(valorIssqn > 0 ? "S" : "N");
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.SOROCABA.getCityCode(),
                        AvailableCities.SOROCABA.getName(),
                        AvailableCities.SOROCABA.getUf(),
                        null));
    }
}
