package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City5201108Dictionary;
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
public class City5201108Handler implements CityHandler {
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        nfse.setIssRetido("S");
        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5201108Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5201108Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City5201108Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5201108Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 4));
                nfse.setCancelada("N");
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5201108Dictionary.SERIE, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5201108Dictionary.SERIE)) {
                nfse.setNumeroNota(content.get(i + 4));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5201108Dictionary.RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5201108Dictionary.RPS)) {
                nfse.setRpsNumero(content.get(i + 4));
                nfse.setRpsSerie(content.get(i + 5));
                indexVisited.add(i + 4);
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5201108Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5201108Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5201108Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5201108Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 3), dateTimeFormatter));
                    indexVisited.add(i + 3);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5201108Dictionary.EMAIL_PREFEITURA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5201108Dictionary.EMAIL_PREFEITURA)) {
                prestador.setNome(content.get(i+1));
                int numberOfLines = i + 7;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(City5201108Dictionary.CPF_CNPJ_PRESTADOR)) {
                        String document = content.get(line).split(" ")[1].replaceAll("[^0-9]", "");
                        prestador.setId(document);
                        nfse.setPrestador(document);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5201108Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5201108Dictionary.TOMADOR_SERVICOS)) {
                int numberOfLines = i + 7;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(City5201108Dictionary.CPF_CNPJ_TOMADOR)) {
                        String document = content.get(line + 3).replace("[^0-9]", "");
                        estabelecimento.setId(document);
                        nfse.setEstabelecimento(document);
                        indexVisited.add(line + 3);
                    } else if (lineContent.startsWith(City5201108Dictionary.RAZAO_SOCIAL)) {
                        estabelecimento.setNome(content.get(line + 3));
                        indexVisited.add(line + 3);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City5201108Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City5201108Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (TextSimilarityComparator.findSimilarity(City5201108Dictionary.MUNICIPIO_TRIBUTACAO, normalizeString(content.get(line))) < THRESHOLD_COMPARISON) {
                    // Get ordem compra
                    OrdemCompra ordemCompra = getOrdemCompra(content.get(line));
                    if (ordemCompra != null) {
                        nfse.setOrdemServico(ordemCompra.getNumero());
                        nfse.setOrdemServicoLinha(ordemCompra.getLinha());
                    }

                    if ((TextSimilarityComparator.findSimilarity(City5201108Dictionary.SERVICO, normalizedContent)) > THRESHOLD_COMPARISON) {
                        nfse.setServico(content.get(line + 1).split(" ")[0]);
                    }

                    discriminacao.append(content.get(line));
                    discriminacao.append("\n");
                    indexVisited.add(line);
                    line++;
                }
                nfse.setDescricao(discriminacao.toString());
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5201108Dictionary.VALOR_TOTAL_NOTA, normalizedContent.split(" = ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(City5201108Dictionary.VALOR_TOTAL_NOTA)) {
                double valor = convertValueToDouble(content.get(i+5).split(" ")[1]);
                nfse.setValorNota(valor);
                nfse.setValorServico(valor);
                indexVisited.add(i+5);
                continue;
            }

            if (normalizedContent.startsWith(City5201108Dictionary.PIS) && labelVisited.add(City5201108Dictionary.PIS)) {
                String[] splitString = content.get(i + 7).split(" ");
                nfse.setValorPis(convertValueToDouble(splitString[splitString.length - 1]));
                indexVisited.add(i + 7);
            }

            if (normalizedContent.startsWith(City5201108Dictionary.INSS) && labelVisited.add(City5201108Dictionary.INSS)) {
                String[] splitString = content.get(i + 7).split(" ");
                nfse.setValorInss(convertValueToDouble(splitString[splitString.length - 1]));
                indexVisited.add(i + 7);
            }

            if (normalizedContent.startsWith(City5201108Dictionary.IR) && labelVisited.add(City5201108Dictionary.IR)) {
                String[] splitString = content.get(i + 7).split(" ");
                nfse.setValorIrrf(convertValueToDouble(splitString[splitString.length - 1]));
                indexVisited.add(i + 7);
            }

            if (normalizedContent.startsWith(City5201108Dictionary.CSLL) && labelVisited.add(City5201108Dictionary.CSLL)) {
                String[] splitString = content.get(i + 7).split(" ");
                nfse.setValorCsll(convertValueToDouble(splitString[splitString.length - 1]));
                indexVisited.add(i + 7);
            }

            if (TextSimilarityComparator.findSimilarity(City5201108Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5201108Dictionary.VALOR_TOTAL_DEDUCOES)) {
                String[] splitString = content.get(i + 5).split(" ");
                nfse.setValorDeducao(convertValueToDouble(splitString[splitString.length - 1]));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5201108Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5201108Dictionary.ALIQUOTA_ISSQN)) {
                String[] splitString = content.get(i + 4).split(" ");
                nfse.setAliqIss(convertValueToDouble(splitString[splitString.length - 1], 4));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5201108Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5201108Dictionary.VALOR_ISS)) {
                String[] splitString = content.get(i + 4).split(" ");
                nfse.setValorIss(convertValueToDouble(splitString[splitString.length - 1]));
                indexVisited.add(i + 4);
            }

            if (TextSimilarityComparator.findSimilarity(City5201108Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5201108Dictionary.ISS_RETIDO)) {
                nfse.setIssRetido(content.get(i + 4).equals("sim") ? "S" : "N");
                indexVisited.add(i + 4);
            }
        }

        if (isInvoice) nfse.setValorNota(nfse.getValorServico());

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.ANAPOLIS.getCityCode(),
                        AvailableCities.ANAPOLIS.getName(),
                        AvailableCities.ANAPOLIS.getUf(),
                        null));
    }
}
